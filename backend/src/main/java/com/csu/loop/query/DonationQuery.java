package com.csu.loop.query;

/**
 * 捐赠列表查询条件。
 *
 * <p>配合 PageHelper 使用：分页参数由 Service 用 {@code PageHelper.startPage} 显式传入，
 * 本类只承载业务筛选条件。</p>
 */
public class DonationQuery {

    /** 我的捐赠（scope=mine） */
    public static final String SCOPE_MINE = "mine";

    /** 待领取（scope=claimable） */
    public static final String SCOPE_CLAIMABLE = "claimable";

    /** 查询范围：mine 我捐出的 / claimable 全部待领取 */
    private String scope;

    /** 接收社团 id：社团账号由后端强制为本人，仅用于校验是否越权 */
    private Integer clubId;

    /** 页码，从 1 开始；空按第 1 页处理 */
    private Integer pageNum;

    /** 捐赠人 id：由 Service 依 scope 组装，非前端入参 */
    private Integer donorId;

    /** 审核状态：由 Service 依 scope 组装，非前端入参 */
    private Integer auditStatus;

    /** 领取状态：由 Service 依 scope 组装，非前端入参 */
    private Integer claimStatus;

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public Integer getClubId() {
        return clubId;
    }

    public void setClubId(Integer clubId) {
        this.clubId = clubId;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public Integer getDonorId() {
        return donorId;
    }

    public void setDonorId(Integer donorId) {
        this.donorId = donorId;
    }

    public Integer getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(Integer auditStatus) {
        this.auditStatus = auditStatus;
    }

    public Integer getClaimStatus() {
        return claimStatus;
    }

    public void setClaimStatus(Integer claimStatus) {
        this.claimStatus = claimStatus;
    }
}
