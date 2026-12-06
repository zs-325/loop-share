package com.csu.loop.dto;

/**
 * 捐赠审核入参。
 *
 * <p>仅待审核（audit_status=0）的记录可被审核；驳回时 {@code auditRemark} 必填。</p>
 */
public class DonationAuditDTO {

    /** 捐赠记录 id（必填） */
    private Integer id;

    /** 审核结果：1 通过 2 驳回（必填） */
    private Integer auditStatus;

    /** 审核意见：驳回时必填 */
    private String auditRemark;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(Integer auditStatus) {
        this.auditStatus = auditStatus;
    }

    public String getAuditRemark() {
        return auditRemark;
    }

    public void setAuditRemark(String auditRemark) {
        this.auditRemark = auditRemark;
    }
}
