package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.config.CreditRule;
import com.csu.loop.config.OrderStateMachine;
import com.csu.loop.config.OrderStatus;
import com.csu.loop.config.PickupPlace;
import com.csu.loop.config.TradeMode;
import com.csu.loop.dto.OrderAppointDTO;
import com.csu.loop.dto.OrderCloseDTO;
import com.csu.loop.dto.OrderCreateDTO;
import com.csu.loop.entity.ExchangeOrder;
import com.csu.loop.entity.Item;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.ExchangeOrderMapper;
import com.csu.loop.mapper.ItemMapper;
import com.csu.loop.security.PermissionUtil;
import com.csu.loop.service.CreditService;
import com.csu.loop.service.ItemService;
import com.csu.loop.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * 流转单服务实现。
 *
 * <p>下单锁定、状态推进、结束解锁全部收敛在这里：Controller 只转发，Mapper 只访问数据，
 * 物品的锁定 / 解锁委托 {@link ItemService}，状态合法性判定委托
 * {@link OrderStateMachine}。</p>
 */
@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    /** 单号日期前缀格式 */
    private static final DateTimeFormatter ORDER_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 单号 / 核销码随机数长度 */
    private static final int RANDOM_LEN = 6;

    /** 随机数上界（10^6） */
    private static final int RANDOM_BOUND = 1_000_000;

    /** 单号唯一索引冲突重试次数 */
    private static final int INSERT_RETRY = 3;

    /** 待确认下单的超时关闭分钟数 */
    private static final int TIMEOUT_MINUTES = 30;

    /** 超时关单的原因文案 */
    private static final String TIMEOUT_REASON = "超时未确认";

    /** 未删除 */
    private static final int NOT_DELETED = 0;

    /** 强随机源：单号 / 核销码 */
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ExchangeOrderMapper orderMapper;
    private final ItemMapper itemMapper;
    private final ItemService itemService;
    private final CreditService creditService;

    public OrderServiceImpl(ExchangeOrderMapper orderMapper,
                            ItemMapper itemMapper,
                            ItemService itemService,
                            CreditService creditService) {
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
        this.itemService = itemService;
        this.creditService = creditService;
    }

    /* ==================== 下单 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer create(OrderCreateDTO dto) {
        PermissionUtil.requireAuthenticated();
        Integer fromUserId = PermissionUtil.currentUserId();

        if (dto == null || dto.getItemId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "物品 id 不能为空");
        }
        if (StringUtils.hasText(dto.getAppointPlace())
                && !PickupPlace.isValid(dto.getAppointPlace())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "面交地点不合法");
        }

        // 1. 目标物品：必须存在、未删除；其所有者即 toUserId
        Item target = itemMapper.selectById(dto.getItemId());
        if (target == null || isDeleted(target)) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (fromUserId.equals(target.getOwnerId())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不能对自己发布的物品下单");
        }

        // 2. 模式取目标物品的 trade_mode，前端不可伪造
        String tradeMode = target.getTradeMode();
        Integer offerItemId = null;
        if (TradeMode.isExchange(tradeMode)) {
            offerItemId = validateExchangeOffer(dto.getOfferItemId(), fromUserId, dto.getItemId());
        }

        // 3. 锁定：去重后按 id 升序，避免并发下多单交叉死锁；任一失败整体回滚
        List<Integer> lockIds = new ArrayList<>(2);
        lockIds.add(target.getId());
        if (offerItemId != null) {
            lockIds.add(offerItemId);
        }
        for (Integer lockId : new TreeSet<>(lockIds)) {
            itemService.lockForOrder(lockId);
        }

        // 4. 组装并落库：单号 yyyyMMdd + 6 位随机数，唯一索引兜底重试
        ExchangeOrder order = buildOrder(dto, target, fromUserId, tradeMode, offerItemId);
        insertWithRetry(order);

        log.info("下单成功 orderId={} orderNo={} mode={} from={} to={}",
                order.getId(), order.getOrderNo(), tradeMode, fromUserId, target.getOwnerId());
        return order.getId();
    }

    /* ==================== 技能互换下单 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer createSkillOrder(Integer fromUserId, Integer toUserId,
                                    LocalDateTime appointTime, String appointPlace) {
        if (fromUserId == null || toUserId == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "技能互换双方不能为空");
        }
        if (fromUserId.equals(toUserId)) {
            throw new BizException(ErrorCode.CANNOT_INVITE_SELF);
        }
        if (StringUtils.hasText(appointPlace) && !PickupPlace.isValid(appointPlace)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "面交地点不合法");
        }

        // 技能单无物品：item_id / offer_item_id 均为空，不锁定任何物品
        ExchangeOrder order = new ExchangeOrder();
        order.setOrderNo(genOrderNo());
        order.setItemId(null);
        order.setFromUserId(fromUserId);
        order.setToUserId(toUserId);
        order.setTradeMode(TradeMode.SKILL.getValue());
        order.setOfferItemId(null);
        order.setOrderStatus(OrderStatus.PENDING_CONFIRM.getCode());
        order.setAppointTime(appointTime);
        order.setAppointPlace(appointPlace);
        order.setVerifyCode(genRandom());
        insertWithRetry(order);

        log.info("技能互换下单成功 orderId={} orderNo={} from={} to={}",
                order.getId(), order.getOrderNo(), fromUserId, toUserId);
        return order.getId();
    }

    /* ==================== 状态推进 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Integer id) {
        ExchangeOrder order = requireOrder(id);
        requireParty(order);
        transit(order, OrderStatus.CONFIRMED.getCode(), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appoint(OrderAppointDTO dto) {
        if (dto == null || dto.getId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "流转单 id 不能为空");
        }
        if (dto.getAppointTime() == null || !StringUtils.hasText(dto.getAppointPlace())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "面交时间与地点不能为空");
        }
        if (!PickupPlace.isValid(dto.getAppointPlace())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "面交地点不合法");
        }
        ExchangeOrder order = requireOrder(dto.getId());
        requireParty(order);
        // 先写面交信息，再走状态机推进到待面交
        ExchangeOrder patch = new ExchangeOrder();
        patch.setId(order.getId());
        patch.setAppointTime(dto.getAppointTime());
        patch.setAppointPlace(dto.getAppointPlace());
        orderMapper.updateById(patch);
        transit(order, OrderStatus.WAIT_FACE.getCode(), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finish(Integer id) {
        ExchangeOrder order = requireOrder(id);
        requireParty(order);
        transit(order, OrderStatus.FINISHED.getCode(), null);
        // 完成后物品进入已完成终态（无需解锁）；技能单无物品，item_id 为空时静默跳过
        itemService.completeForOrder(order.getItemId());
        if (order.getOfferItemId() != null) {
            itemService.completeForOrder(order.getOfferItemId());
        }
        // 交付核销完成：双方各 +5 诚信积分（统一走 CreditService，不直接写 user 表）
        creditService.change(order.getFromUserId(), CreditRule.FINISH, order.getId(), "完成流转");
        creditService.change(order.getToUserId(), CreditRule.FINISH, order.getId(), "完成流转");
    }

    /* ==================== 结束：取消 / 违约 / 超时 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(OrderCloseDTO dto) {
        if (dto == null || dto.getId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "流转单 id 不能为空");
        }
        ExchangeOrder order = requireOrder(dto.getId());
        requireParty(order);
        transit(order, OrderStatus.CANCELED.getCode(), dto.getCloseReason());
        unlockItems(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void breach(OrderCloseDTO dto) {
        if (dto == null || dto.getId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "流转单 id 不能为空");
        }
        ExchangeOrder order = requireOrder(dto.getId());
        requireParty(order);
        transit(order, OrderStatus.BREACHED.getCode(), dto.getCloseReason());
        unlockItems(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unlockItems(Integer orderId) {
        ExchangeOrder order = requireOrder(orderId);
        // 成对解锁：目标物品 + 交换物品，仅解锁本单涉及的
        itemService.unlockForOrder(order.getItemId());
        if (order.getOfferItemId() != null) {
            itemService.unlockForOrder(order.getOfferItemId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int closeTimeoutOrders() {
        LocalDateTime before = LocalDateTime.now().minusMinutes(TIMEOUT_MINUTES);
        List<ExchangeOrder> timeouts = orderMapper.selectTimeout(before);
        int closed = 0;
        for (ExchangeOrder order : timeouts) {
            // 条件更新：仍为待确认才关闭，避免与用户操作竞争
            int rows = orderMapper.updateStatus(order.getId(),
                    OrderStatus.PENDING_CONFIRM.getCode(), OrderStatus.CANCELED.getCode());
            if (rows == 0) {
                continue;
            }
            ExchangeOrder patch = new ExchangeOrder();
            patch.setId(order.getId());
            patch.setCloseReason(TIMEOUT_REASON);
            orderMapper.updateById(patch);
            unlockItems(order.getId());
            closed++;
        }
        if (closed > 0) {
            log.info("超时关单完成，共关闭 {} 单", closed);
        }
        return closed;
    }

    /* ==================== 内部方法 ==================== */

    /** 校验交换物品：非空、属于发起人、在售、且不同于目标物品；返回其 id。 */
    private Integer validateExchangeOffer(Integer offerItemId, Integer fromUserId, Integer targetItemId) {
        if (offerItemId == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "交换模式必须提供换出的物品");
        }
        if (offerItemId.equals(targetItemId)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "换出物品不能与目标物品相同");
        }
        Item offer = itemMapper.selectById(offerItemId);
        if (offer == null || isDeleted(offer)) {
            throw new BizException(ErrorCode.NOT_FOUND, "换出物品不存在");
        }
        // 必须属于发起人（否则是拿别人的物品换东西）
        if (!fromUserId.equals(offer.getOwnerId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "换出物品必须属于本人");
        }
        // 必须在售：不在售时由随后的 lockForOrder 条件更新兜底抛 2004
        return offer.getId();
    }

    /** 组装待入库的流转单。 */
    private ExchangeOrder buildOrder(OrderCreateDTO dto, Item target, Integer fromUserId,
                                     String tradeMode, Integer offerItemId) {
        ExchangeOrder order = new ExchangeOrder();
        order.setOrderNo(genOrderNo());
        order.setItemId(target.getId());
        order.setFromUserId(fromUserId);
        order.setToUserId(target.getOwnerId());
        order.setTradeMode(tradeMode);
        order.setOfferItemId(offerItemId);
        order.setOrderStatus(OrderStatus.PENDING_CONFIRM.getCode());
        order.setAppointTime(dto.getAppointTime());
        order.setAppointPlace(dto.getAppointPlace());
        order.setVerifyCode(genRandom());
        return order;
    }

    /** 落库：单号唯一索引冲突时重试，仍失败抛 DUPLICATE。 */
    private void insertWithRetry(ExchangeOrder order) {
        for (int attempt = 1; attempt <= INSERT_RETRY; attempt++) {
            try {
                orderMapper.insert(order);
                return;
            } catch (DuplicateKeyException e) {
                // 单号撞车，换一个再试
                order.setOrderNo(genOrderNo());
                log.warn("流转单号冲突，第 {} 次重试 orderNo={}", attempt, order.getOrderNo());
            }
        }
        throw new BizException(ErrorCode.DUPLICATE, "下单失败，请重试");
    }

    /**
     * 状态机推进：校验相邻合法边 + 条件更新，可附带结束原因。
     *
     * @param order       当前订单（读到的状态即期望的 from）
     * @param to          目标状态
     * @param closeReason 结束原因（取消 / 违约时填写，可空）
     */
    private void transit(ExchangeOrder order, int to, String closeReason) {
        int from = order.getOrderStatus() == null
                ? OrderStatus.PENDING_CONFIRM.getCode() : order.getOrderStatus();
        if (!OrderStateMachine.canTransit(from, to)) {
            throw new BizException(ErrorCode.STATUS_NOT_ALLOWED);
        }
        int rows = orderMapper.updateStatus(order.getId(), from, to);
        if (rows == 0) {
            // 并发下状态已被他人改变
            throw new BizException(ErrorCode.STATUS_NOT_ALLOWED);
        }
        if (StringUtils.hasText(closeReason)) {
            ExchangeOrder patch = new ExchangeOrder();
            patch.setId(order.getId());
            patch.setCloseReason(closeReason);
            orderMapper.updateById(patch);
        }
        log.info("流转单状态流转 id={} {} -> {}", order.getId(), from, to);
    }

    /** 取流转单，不存在抛 2020。 */
    private ExchangeOrder requireOrder(Integer id) {
        if (id == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "流转单 id 不能为空");
        }
        ExchangeOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return order;
    }

    /** 校验当前用户是流转单双方之一，否则抛 1003。 */
    private void requireParty(ExchangeOrder order) {
        PermissionUtil.checkParty(order.getFromUserId(), order.getToUserId());
    }

    private boolean isDeleted(Item item) {
        return item.getIsDeleted() != null && item.getIsDeleted() != NOT_DELETED;
    }

    /** 单号：yyyyMMdd + 6 位随机数。 */
    private String genOrderNo() {
        return LocalDateTime.now().format(ORDER_NO_DATE) + genRandom();
    }

    /** 6 位补零随机数，用作单号后缀与核销码。 */
    private String genRandom() {
        return String.format("%0" + RANDOM_LEN + "d", RANDOM.nextInt(RANDOM_BOUND));
    }
}
