package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.common.PageResult;
import com.csu.loop.common.SensitiveWord;
import com.csu.loop.common.Role;
import com.csu.loop.config.ItemCondition;
import com.csu.loop.config.ItemStatus;
import com.csu.loop.config.PickupPlace;
import com.csu.loop.config.TradeMode;
import com.csu.loop.dto.ItemSaveDTO;
import com.csu.loop.dto.ItemStatusDTO;
import com.csu.loop.entity.Item;
import com.csu.loop.entity.ItemImage;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.ItemImageMapper;
import com.csu.loop.mapper.ItemMapper;
import com.csu.loop.query.ItemQuery;
import com.csu.loop.security.PermissionUtil;
import com.csu.loop.service.FileService;
import com.csu.loop.service.ItemService;
import com.csu.loop.vo.ItemVO;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 闲置物品服务实现。
 *
 * <p>校验、状态机、图片落盘全部收敛在这里：Controller 只转发，Mapper 只访问数据。</p>
 */
@Service
public class ItemServiceImpl implements ItemService {

    private static final Logger log = LoggerFactory.getLogger(ItemServiceImpl.class);

    /** 标题长度下限 / 上限 */
    private static final int TITLE_MIN = 4;
    private static final int TITLE_MAX = 40;

    /** 描述长度上限 */
    private static final int DESC_MAX = 500;

    /** 图片数量下限 / 上限 */
    private static final int IMAGE_MIN = 1;
    private static final int IMAGE_MAX = 5;

    /** 在售物品数量上限 */
    private static final int ON_SALE_LIMIT = 10;

    /** 同类均价上限倍数 */
    private static final int PRICE_AVG_MULTIPLIER = 3;

    /** 均价样本数下限：不足则跳过均价上限校验，避免冷启动误拦 */
    private static final int AVG_SAMPLE_MIN = 5;

    /** 租赁天数下限 / 上限 */
    private static final int RENT_DAYS_MIN = 1;
    private static final int RENT_DAYS_MAX = 30;

    /** 我的发布每页条数 */
    private static final int MY_PAGE_SIZE = 12;

    /** 未删除 */
    private static final int NOT_DELETED = 0;
    /** 已删除 */
    private static final int DELETED = 1;

    private final ItemMapper itemMapper;
    private final ItemImageMapper itemImageMapper;
    private final FileService fileService;

    public ItemServiceImpl(ItemMapper itemMapper,
                           ItemImageMapper itemImageMapper,
                           FileService fileService) {
        this.itemMapper = itemMapper;
        this.itemImageMapper = itemImageMapper;
        this.fileService = fileService;
    }

    /* ==================== 发布 / 编辑 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer save(ItemSaveDTO dto, List<MultipartFile> images) {
        // 1. 未认证不可发布（抛 1006）
        PermissionUtil.requireAuthenticated();
        Integer userId = PermissionUtil.currentUserId();

        // 2. 表单校验
        validate(dto, images);

        boolean edit = dto.getId() != null;
        Integer itemId;
        if (edit) {
            Item exist = requireOwnedItem(dto.getId());
            itemId = exist.getId();
            // 编辑：保留原状态，图片整体替换（先清后插）
            Item update = buildEntity(dto, userId);
            update.setId(itemId);
            itemMapper.updateById(update);
            itemImageMapper.deleteByItemId(itemId);
            fileService.deleteDir(itemId.longValue());
        } else {
            // 3. 在售上限：同一账号 <= 10 件
            if (itemMapper.countOnSale(userId, null) >= ON_SALE_LIMIT) {
                throw new BizException(ErrorCode.PUBLISH_LIMIT);
            }
            // 新增：待审核、未删除
            Item entity = buildEntity(dto, userId);
            entity.setStatus(ItemStatus.PENDING.getCode());
            entity.setIsDeleted(NOT_DELETED);
            itemMapper.insert(entity);
            itemId = entity.getId();
        }

        // 4. 图片落盘：第一张作封面
        String cover = saveImages(itemId, images);
        Item coverUpdate = new Item();
        coverUpdate.setId(itemId);
        coverUpdate.setCoverUrl(cover);
        itemMapper.updateById(coverUpdate);

        log.info("物品{}成功 itemId={} ownerId={}", edit ? "编辑" : "发布", itemId, userId);
        return itemId;
    }

    /* ==================== 上下架 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(ItemStatusDTO dto) {
        if (dto == null || dto.getId() == null || dto.getTargetStatus() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "物品 id 与目标状态不能为空");
        }
        int target = dto.getTargetStatus();
        // 只允许上架(1) / 下架(4)
        if (target != ItemStatus.ON_SALE.getCode() && target != ItemStatus.OFF_SHELF.getCode()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "仅支持上架或下架");
        }
        Item item = requireOwnedItem(dto.getId());
        transit(item.getId(), item.getStatus(), target);
    }

    /* ==================== 逻辑删除 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Integer id) {
        Item item = requireOwnedItem(id);
        Item update = new Item();
        update.setId(item.getId());
        update.setIsDeleted(DELETED);
        itemMapper.updateById(update);
        // 清理图片目录，数据库记录保留
        fileService.deleteDir(item.getId().longValue());
        log.info("物品逻辑删除 itemId={} ownerId={}", item.getId(), item.getOwnerId());
    }

    /* ==================== 我的发布 ==================== */

    @Override
    public PageResult<ItemVO> my(ItemQuery query) {
        Integer userId = PermissionUtil.currentUserId();
        int pageNum = (query != null && query.getPageNum() != null) ? query.getPageNum() : 1;

        Item condition = new Item();
        condition.setOwnerId(userId);
        condition.setIsDeleted(NOT_DELETED);
        if (query != null && query.getStatus() != null) {
            condition.setStatus(query.getStatus());
        }

        PageHelper.startPage(pageNum, MY_PAGE_SIZE);
        List<Item> list = itemMapper.selectPage(condition);
        PageInfo<Item> pageInfo = new PageInfo<>(list);

        List<ItemVO> vos = new ArrayList<>(list.size());
        for (Item item : list) {
            vos.add(toVO(item));
        }
        return new PageResult<>(pageInfo.getTotal(), vos, pageInfo.getPages());
    }

    /* ==================== 状态机：唯一改状态入口 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transit(Integer id, Integer from, Integer to) {
        if (!ItemStatus.canTransit(from, to)) {
            throw new BizException(ErrorCode.STATUS_NOT_ALLOWED);
        }
        Item item = itemMapper.selectById(id);
        if (item == null || isDeleted(item)) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        // 权限：审核边（from=0）归管理员；其余边归物主本人
        if (from == ItemStatus.PENDING.getCode()) {
            PermissionUtil.checkRole(Role.ADMIN.getCode());
        } else {
            PermissionUtil.checkOwner(item.getOwnerId());
        }
        // 条件更新：from 不匹配则影响 0 行，防并发与越级流转
        int rows = itemMapper.updateStatus(id, from, to);
        if (rows == 0) {
            throw new BizException(ErrorCode.STATUS_NOT_ALLOWED);
        }
        log.info("物品状态流转 id={} {} -> {}", id, from, to);
    }

    /* ==================== 流转单联动的锁定 / 解锁 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void lockForOrder(Integer id) {
        if (id == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "物品 id 不能为空");
        }
        Item item = itemMapper.selectById(id);
        if (item == null || isDeleted(item)) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        // 条件更新：仅当仍为在售才锁定；影响 0 行说明已被他人抢先
        int rows = itemMapper.updateStatus(id, ItemStatus.ON_SALE.getCode(),
                ItemStatus.LOCKED.getCode());
        if (rows == 0) {
            throw new BizException(ErrorCode.ITEM_TAKEN);
        }
        log.info("下单锁定物品 id={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unlockForOrder(Integer id) {
        if (id == null) {
            return;
        }
        // 仅当前为锁定时才解锁，否则静默跳过（幂等）
        int rows = itemMapper.updateStatus(id, ItemStatus.LOCKED.getCode(),
                ItemStatus.ON_SALE.getCode());
        if (rows > 0) {
            log.info("下单解锁物品 id={}", id);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeForOrder(Integer id) {
        if (id == null) {
            return;
        }
        // 仅当前为锁定时才置完成，否则静默跳过（幂等）
        int rows = itemMapper.updateStatus(id, ItemStatus.LOCKED.getCode(),
                ItemStatus.FINISHED.getCode());
        if (rows > 0) {
            log.info("流转完成物品 id={}", id);
        }
    }

    /* ==================== 内部方法 ==================== */

    /** 校验表单：标题/描述/敏感词/图片/价格/租赁/枚举。 */
    private void validate(ItemSaveDTO dto, List<MultipartFile> images) {
        if (dto == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "参数不能为空");
        }
        // 标题 4~40 字
        String title = dto.getTitle() == null ? null : dto.getTitle().trim();
        if (!StringUtils.hasText(title)
                || title.length() < TITLE_MIN || title.length() > TITLE_MAX) {
            throw new BizException(ErrorCode.PARAM_ERROR,
                    "标题长度需为 " + TITLE_MIN + "~" + TITLE_MAX + " 字");
        }
        // 描述 <= 500 字
        String desc = dto.getDescription();
        if (desc != null && desc.length() > DESC_MAX) {
            throw new BizException(ErrorCode.PARAM_ERROR, "描述不能超过 " + DESC_MAX + " 字");
        }
        // 敏感词：标题 + 描述
        if (SensitiveWord.contains(title) || SensitiveWord.contains(desc)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "内容包含敏感词，请修改后重试");
        }
        // 图片 1~5 张
        int imageCount = images == null ? 0 : images.size();
        if (imageCount < IMAGE_MIN || imageCount > IMAGE_MAX) {
            throw new BizException(ErrorCode.IMAGE_LIMIT,
                    "图片数量需为 " + IMAGE_MIN + "~" + IMAGE_MAX + " 张");
        }
        // 分类
        if (dto.getCategoryId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "分类不能为空");
        }
        // 成色：填了必须合法
        if (StringUtils.hasText(dto.getConditionLevel())
                && !ItemCondition.isValid(dto.getConditionLevel())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "成色取值不合法");
        }
        // 流转模式：必填且合法
        if (!TradeMode.isValid(dto.getTradeMode())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "流转模式不合法");
        }
        // 面交地点：填了必须合法
        if (StringUtils.hasText(dto.getTradePlace())
                && !PickupPlace.isValid(dto.getTradePlace())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "面交地点不合法");
        }
        // 租赁：必填 daily_rent(>0) 与 max_rent_days(1~30)
        if (TradeMode.isRent(dto.getTradeMode())) {
            if (dto.getDailyRent() == null
                    || dto.getDailyRent().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.RENT_DAYS_INVALID, "日租金必须大于 0");
            }
            Integer days = dto.getMaxRentDays();
            if (days == null || days < RENT_DAYS_MIN || days > RENT_DAYS_MAX) {
                throw new BizException(ErrorCode.RENT_DAYS_INVALID,
                        "最长可租天数需为 " + RENT_DAYS_MIN + "~" + RENT_DAYS_MAX + " 天");
            }
        }
        // 寄售：价格 > 0 且不高于同类均价 3 倍（样本不足或均价为 0 时跳过）
        if (TradeMode.isConsign(dto.getTradeMode())) {
            BigDecimal price = dto.getPrice();
            if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.PRICE_INVALID, "价格必须大于 0");
            }
            BigDecimal avg = itemMapper.selectAvgPrice(dto.getCategoryId(), dto.getId());
            int sample = itemMapper.countByCategory(dto.getCategoryId(), dto.getId());
            if (avg != null && avg.compareTo(BigDecimal.ZERO) > 0 && sample >= AVG_SAMPLE_MIN) {
                BigDecimal ceiling = avg.multiply(BigDecimal.valueOf(PRICE_AVG_MULTIPLIER));
                if (price.compareTo(ceiling) > 0) {
                    throw new BizException(ErrorCode.PRICE_INVALID,
                            "价格不得高于同类均价的 " + PRICE_AVG_MULTIPLIER + " 倍");
                }
            }
        }
    }

    /** 由 DTO 组装实体（不含 id/status/isDeleted，由调用方补齐）。 */
    private Item buildEntity(ItemSaveDTO dto, Integer userId) {
        Item item = new Item();
        item.setOwnerId(userId);
        item.setTitle(dto.getTitle().trim());
        item.setCategoryId(dto.getCategoryId());
        item.setConditionLevel(dto.getConditionLevel());
        item.setTradeMode(dto.getTradeMode());
        item.setExpectItem(dto.getExpectItem());
        item.setPrice(dto.getPrice());
        item.setDailyRent(dto.getDailyRent());
        item.setMaxRentDays(dto.getMaxRentDays());
        item.setCampus(dto.getCampus());
        item.setTradePlace(dto.getTradePlace());
        item.setDescription(dto.getDescription());
        return item;
    }

    /** 图片落盘：逐张调 FileService，第一张作封面；返回封面相对路径。 */
    private String saveImages(Integer itemId, List<MultipartFile> images) {
        String cover = null;
        if (CollectionUtils.isEmpty(images)) {
            return null;
        }
        for (int i = 0; i < images.size(); i++) {
            String url = fileService.saveImage(images.get(i), itemId.longValue());
            if (i == 0) {
                cover = url;
            }
            ItemImage image = new ItemImage();
            image.setItemId(itemId);
            image.setImgUrl(url);
            image.setSortNo(i);
            itemImageMapper.insert(image);
        }
        return cover;
    }

    /** 取本人名下、未删除的物品；不存在抛 2020，非本人抛 1003。 */
    private Item requireOwnedItem(Integer id) {
        if (id == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "物品 id 不能为空");
        }
        Item item = itemMapper.selectById(id);
        if (item == null || isDeleted(item)) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        PermissionUtil.checkOwner(item.getOwnerId());
        return item;
    }

    private boolean isDeleted(Item item) {
        return item.getIsDeleted() != null && item.getIsDeleted() == DELETED;
    }

    /** 实体转列表出参，不外泄 ownerId / isDeleted。 */
    private ItemVO toVO(Item item) {
        ItemVO vo = new ItemVO();
        vo.setId(item.getId());
        vo.setTitle(item.getTitle());
        vo.setCoverUrl(item.getCoverUrl());
        vo.setCategoryId(item.getCategoryId());
        vo.setConditionLevel(item.getConditionLevel());
        vo.setTradeMode(item.getTradeMode());
        vo.setPrice(item.getPrice());
        vo.setDailyRent(item.getDailyRent());
        vo.setMaxRentDays(item.getMaxRentDays());
        vo.setCampus(item.getCampus());
        vo.setTradePlace(item.getTradePlace());
        vo.setStatus(item.getStatus());
        vo.setViewCount(item.getViewCount());
        vo.setCreateTime(item.getCreateTime());
        return vo;
    }
}
