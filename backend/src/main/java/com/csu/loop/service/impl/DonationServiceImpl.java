package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.common.PageResult;
import com.csu.loop.common.Role;
import com.csu.loop.config.DonationAuditStatus;
import com.csu.loop.config.DonationClaimStatus;
import com.csu.loop.config.ItemStatus;
import com.csu.loop.dto.DonationApplyDTO;
import com.csu.loop.dto.DonationAuditDTO;
import com.csu.loop.dto.DonationClaimDTO;
import com.csu.loop.entity.Donation;
import com.csu.loop.entity.Item;
import com.csu.loop.entity.User;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.DonationMapper;
import com.csu.loop.mapper.ItemMapper;
import com.csu.loop.mapper.UserMapper;
import com.csu.loop.query.DonationQuery;
import com.csu.loop.security.PermissionUtil;
import com.csu.loop.service.CertificateService;
import com.csu.loop.service.DonationService;
import com.csu.loop.service.ItemService;
import com.csu.loop.vo.DonationVO;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * 闲置快捐服务实现。
 *
 * <p>闭环：申请（锁定物品 + 待审核）→ 审核（通过生成凭证 / 驳回解锁）→ 领取（条件更新 + 物品完成）。
 * 物品状态全部委托 {@link ItemService}，凭证 PDF 由 {@link CertificateService} 在审核事务提交后生成。</p>
 */
@Service
public class DonationServiceImpl implements DonationService {

    private static final Logger log = LoggerFactory.getLogger(DonationServiceImpl.class);

    /** 凭证号前缀 */
    private static final String CERT_PREFIX = "CSU";

    /** 凭证号年月格式 */
    private static final DateTimeFormatter CERT_MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    /** 凭证号随机流水长度（6 位） */
    private static final int RANDOM_LEN = 6;

    /** 随机流水上界（10^6） */
    private static final int RANDOM_BOUND = 1_000_000;

    /** 凭证号唯一性冲突重试次数 */
    private static final int CERT_RETRY = 5;

    /** 列表每页条数 */
    private static final int PAGE_SIZE = 12;

    /** 未删除 */
    private static final int NOT_DELETED = 0;

    /** 强随机源：凭证号流水 */
    private static final SecureRandom RANDOM = new SecureRandom();

    private final DonationMapper donationMapper;
    private final ItemMapper itemMapper;
    private final UserMapper userMapper;
    private final ItemService itemService;
    private final CertificateService certificateService;

    public DonationServiceImpl(DonationMapper donationMapper,
                               ItemMapper itemMapper,
                               UserMapper userMapper,
                               ItemService itemService,
                               CertificateService certificateService) {
        this.donationMapper = donationMapper;
        this.itemMapper = itemMapper;
        this.userMapper = userMapper;
        this.itemService = itemService;
        this.certificateService = certificateService;
    }

    /* ==================== 申请 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer apply(DonationApplyDTO dto) {
        PermissionUtil.requireAuthenticated();
        Integer donorId = PermissionUtil.currentUserId();

        if (dto == null || dto.getItemId() == null || dto.getClubId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "物品与接收社团不能为空");
        }

        // 1. 物品必须存在、未删除、属于本人且在售
        Item item = itemMapper.selectById(dto.getItemId());
        if (item == null || isDeleted(item)) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (!donorId.equals(item.getOwnerId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能捐赠自己发布的物品");
        }
        if (!Integer.valueOf(ItemStatus.ON_SALE.getCode()).equals(item.getStatus())) {
            throw new BizException(ErrorCode.DONATE_NOT_ALLOWED);
        }

        // 2. 接收社团必须是 role=club 的账号
        User club = userMapper.selectById(dto.getClubId());
        if (club == null || !Role.CLUB.getCode().equals(club.getRole())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "接收社团不存在");
        }

        // 3. 防重复：同一物品已有进行中的捐赠
        if (donationMapper.countActiveByItem(item.getId()) > 0) {
            throw new BizException(ErrorCode.DUPLICATE, "该物品已提交过捐赠");
        }

        // 4. 条件更新锁定物品（在售→锁定），并发被抢抛 2004
        itemService.lockForOrder(item.getId());

        // 5. 写入待审核记录
        Donation donation = new Donation();
        donation.setItemId(item.getId());
        donation.setDonorId(donorId);
        donation.setClubId(club.getId());
        donation.setAuditStatus(DonationAuditStatus.PENDING.getCode());
        donation.setClaimStatus(DonationClaimStatus.WAITING.getCode());
        donationMapper.insert(donation);

        log.info("捐赠申请成功 donationId={} itemId={} donorId={} clubId={}",
                donation.getId(), item.getId(), donorId, club.getId());
        return donation.getId();
    }

    /* ==================== 列表 ==================== */

    @Override
    public PageResult<DonationVO> list(DonationQuery query) {
        Integer userId = PermissionUtil.currentUserId();
        String scope = query == null ? null : query.getScope();

        DonationQuery condition = new DonationQuery();
        if (DonationQuery.SCOPE_MINE.equals(scope)) {
            condition.setDonorId(userId);
        } else if (DonationQuery.SCOPE_CLAIMABLE.equals(scope)) {
            // 待领取：已通过审核且尚未被领取
            condition.setAuditStatus(DonationAuditStatus.PASSED.getCode());
            condition.setClaimStatus(DonationClaimStatus.WAITING.getCode());
        } else {
            throw new BizException(ErrorCode.PARAM_ERROR, "scope 仅支持 mine 或 claimable");
        }

        // 社团账号只能看本社团的数据：显式指定他人 clubId 即越权
        if (Role.CLUB.getCode().equals(PermissionUtil.currentRole())) {
            Integer clubId = query.getClubId();
            if (clubId != null && !clubId.equals(userId)) {
                throw new BizException(ErrorCode.FORBIDDEN);
            }
            condition.setClubId(userId);
        } else if (query.getClubId() != null) {
            // 非社团账号：clubId 作为可选筛选条件
            condition.setClubId(query.getClubId());
        }

        int pageNum = query.getPageNum() != null ? query.getPageNum() : 1;
        PageHelper.startPage(pageNum, PAGE_SIZE);
        List<DonationVO> list = donationMapper.selectPageVO(condition);
        PageInfo<DonationVO> pageInfo = new PageInfo<>(list);
        return new PageResult<>(pageInfo.getTotal(), list, pageInfo.getPages());
    }

    /* ==================== 审核 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(DonationAuditDTO dto) {
        PermissionUtil.requireAuthenticated();
        Integer auditUserId = PermissionUtil.currentUserId();

        if (dto == null || dto.getId() == null || dto.getAuditStatus() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "记录 id 与审核结果不能为空");
        }
        int auditStatus = dto.getAuditStatus();
        if (auditStatus != DonationAuditStatus.PASSED.getCode()
                && auditStatus != DonationAuditStatus.REJECTED.getCode()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "审核结果仅支持通过或驳回");
        }

        Donation donation = donationMapper.selectById(dto.getId());
        if (donation == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        // 仅接收社团本人可审核
        PermissionUtil.checkRole(Role.CLUB.getCode());
        if (!auditUserId.equals(donation.getClubId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        if (!Integer.valueOf(DonationAuditStatus.PENDING.getCode()).equals(donation.getAuditStatus())) {
            throw new BizException(ErrorCode.STATUS_NOT_ALLOWED);
        }

        User auditor = userMapper.selectById(auditUserId);
        String auditUser = auditor == null ? null : auditor.getUsername();

        Donation update = new Donation();
        update.setId(donation.getId());
        update.setAuditUser(auditUser);
        update.setAuditTime(LocalDateTime.now());

        if (auditStatus == DonationAuditStatus.PASSED.getCode()) {
            // 通过：生成凭证号，置为待领取；物品保持锁定，待领取后再置完成
            update.setAuditStatus(DonationAuditStatus.PASSED.getCode());
            update.setCertificateNo(genCertificateNo());
            update.setClaimStatus(DonationClaimStatus.WAITING.getCode());
            update.setAuditRemark(dto.getAuditRemark());
        } else {
            // 驳回：意见必填，物品解锁回在售
            if (!StringUtils.hasText(dto.getAuditRemark())) {
                throw new BizException(ErrorCode.PARAM_ERROR, "驳回必须填写审核意见");
            }
            update.setAuditStatus(DonationAuditStatus.REJECTED.getCode());
            update.setAuditRemark(dto.getAuditRemark());
        }

        int rows = donationMapper.updateAudit(update);
        if (rows == 0) {
            throw new BizException(ErrorCode.STATUS_NOT_ALLOWED);
        }

        if (auditStatus == DonationAuditStatus.REJECTED.getCode()) {
            itemService.unlockForOrder(donation.getItemId());
            log.info("捐赠驳回 donationId={} itemId={}", donation.getId(), donation.getItemId());
            return;
        }

        log.info("捐赠审核通过 donationId={} certificateNo={}", donation.getId(), update.getCertificateNo());
        // 事务提交后再生成 PDF；失败只记日志，标记为稍后重试（下载接口读不到会现场重生）
        final Integer donationId = donation.getId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    certificateService.generateQuietly(donationMapper.selectVOById(donationId));
                }
            });
        } else {
            certificateService.generateQuietly(donationMapper.selectVOById(donationId));
        }
    }

    /* ==================== 领取 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void claim(DonationClaimDTO dto) {
        PermissionUtil.requireAuthenticated();
        Integer claimerId = PermissionUtil.currentUserId();

        if (dto == null || dto.getId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "记录 id 不能为空");
        }

        Donation donation = donationMapper.selectById(dto.getId());
        if (donation == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (claimerId.equals(donation.getDonorId())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不能领取自己捐赠的物品");
        }
        if (!Integer.valueOf(DonationAuditStatus.PASSED.getCode()).equals(donation.getAuditStatus())) {
            throw new BizException(ErrorCode.STATUS_NOT_ALLOWED);
        }

        // 条件更新：claim_status 0→1，0 行说明已被他人抢先
        int rows = donationMapper.updateClaim(donation.getId(), claimerId, LocalDateTime.now());
        if (rows == 0) {
            throw new BizException(ErrorCode.DONATION_CLAIMED);
        }
        // 领取成功后物品置为已完成
        itemService.completeForOrder(donation.getItemId());

        log.info("捐赠领取成功 donationId={} claimerId={} itemId={}",
                donation.getId(), claimerId, donation.getItemId());
    }

    /* ==================== 凭证 ==================== */

    @Override
    public DonationVO certificate(Integer id) {
        if (id == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "记录 id 不能为空");
        }
        DonationVO vo = donationMapper.selectVOById(id);
        if (vo == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        if (!Integer.valueOf(DonationAuditStatus.PASSED.getCode()).equals(vo.getAuditStatus())) {
            throw new BizException(ErrorCode.STATUS_NOT_ALLOWED, "仅已通过的捐赠可下载凭证");
        }
        // 仅捐赠人或接收社团可下载
        PermissionUtil.checkParty(vo.getDonorId(), vo.getClubId());
        return vo;
    }

    /* ==================== 内部方法 ==================== */

    /** 凭证号：CSU + yyyyMM + 6 位流水；查询去重，冲突换号重试。 */
    private String genCertificateNo() {
        for (int attempt = 1; attempt <= CERT_RETRY; attempt++) {
            String no = CERT_PREFIX + LocalDateTime.now().format(CERT_MONTH)
                    + String.format("%0" + RANDOM_LEN + "d", RANDOM.nextInt(RANDOM_BOUND));
            if (donationMapper.countByCertificateNo(no) == 0) {
                return no;
            }
            log.warn("凭证号冲突，第 {} 次重试 no={}", attempt, no);
        }
        throw new BizException(ErrorCode.DUPLICATE, "凭证号生成失败，请重试");
    }

    private boolean isDeleted(Item item) {
        return item.getIsDeleted() != null && !Objects.equals(item.getIsDeleted(), NOT_DELETED);
    }
}
