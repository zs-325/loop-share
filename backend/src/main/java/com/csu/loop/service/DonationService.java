package com.csu.loop.service;

import com.csu.loop.common.PageResult;
import com.csu.loop.dto.DonationApplyDTO;
import com.csu.loop.dto.DonationAuditDTO;
import com.csu.loop.dto.DonationClaimDTO;
import com.csu.loop.query.DonationQuery;
import com.csu.loop.vo.DonationVO;

/**
 * 闲置快捐服务：申请 → 审核 → 领凭证 → 领取闭环。
 *
 * <p>物品状态不直接写入，一律委托 {@link ItemService} 的锁定 / 解锁 / 完成方法；
 * 捐赠记录的审核与领取用条件更新保证并发安全。</p>
 */
public interface DonationService {

    /**
     * 申请捐赠：物品须为本人名下在售（status=1），提交后锁定物品并写入待审核记录。
     *
     * @param dto 物品 id 与接收社团 id
     * @return 捐赠记录 id
     */
    Integer apply(DonationApplyDTO dto);

    /**
     * 捐赠列表：scope=mine 我捐出的 / claimable 待领取；社团账号强制按本社团过滤。
     *
     * @param query 范围、社团与页码
     * @return 分页结果
     */
    PageResult<DonationVO> list(DonationQuery query);

    /**
     * 审核：通过则生成凭证号并置为待领取（物品保持锁定）；驳回须填意见并解锁物品。
     *
     * @param dto 记录 id、审核结果与意见
     */
    void audit(DonationAuditDTO dto);

    /**
     * 领取：在校学生领取待领取记录，条件更新 0→1 并置物品已完成。
     *
     * @param dto 记录 id
     */
    void claim(DonationClaimDTO dto);

    /**
     * 取凭证下载所需出参（含权限校验：捐赠人或接收社团可下载）。
     *
     * @param id 捐赠记录 id
     * @return 捐赠出参
     */
    DonationVO certificate(Integer id);
}
