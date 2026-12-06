package com.csu.loop.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 捐赠记录表实体，对应表 {@code donation}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class Donation implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 捐赠物品id */
    private Integer itemId;

    /** 捐赠人id */
    private Integer donorId;

    /** 接收社团用户id */
    private Integer clubId;

    /** 审核状态：0待审核 1通过 2驳回 */
    private Integer auditStatus;

    /** 审核人账号 */
    private String auditUser;

    /** 审核时间 */
    private LocalDateTime auditTime;

    /** 审核意见 */
    private String auditRemark;

    /** 捐赠凭证编号 */
    private String certificateNo;

    /** 领取状态：0待领取 1已领取 */
    private Integer claimStatus;

    /** 领取人id */
    private Integer claimerId;

    /** 领取时间 */
    private LocalDateTime claimTime;

    /** 申请时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getDonorId() {
        return donorId;
    }

    public void setDonorId(Integer donorId) {
        this.donorId = donorId;
    }

    public Integer getClubId() {
        return clubId;
    }

    public void setClubId(Integer clubId) {
        this.clubId = clubId;
    }

    public Integer getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(Integer auditStatus) {
        this.auditStatus = auditStatus;
    }

    public String getAuditUser() {
        return auditUser;
    }

    public void setAuditUser(String auditUser) {
        this.auditUser = auditUser;
    }

    public LocalDateTime getAuditTime() {
        return auditTime;
    }

    public void setAuditTime(LocalDateTime auditTime) {
        this.auditTime = auditTime;
    }

    public String getAuditRemark() {
        return auditRemark;
    }

    public void setAuditRemark(String auditRemark) {
        this.auditRemark = auditRemark;
    }

    public String getCertificateNo() {
        return certificateNo;
    }

    public void setCertificateNo(String certificateNo) {
        this.certificateNo = certificateNo;
    }

    public Integer getClaimStatus() {
        return claimStatus;
    }

    public void setClaimStatus(Integer claimStatus) {
        this.claimStatus = claimStatus;
    }

    public Integer getClaimerId() {
        return claimerId;
    }

    public void setClaimerId(Integer claimerId) {
        this.claimerId = claimerId;
    }

    public LocalDateTime getClaimTime() {
        return claimTime;
    }

    public void setClaimTime(LocalDateTime claimTime) {
        this.claimTime = claimTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return "Donation{" +
                "id=" + id +
                ", itemId=" + itemId +
                ", donorId=" + donorId +
                ", clubId=" + clubId +
                ", auditStatus=" + auditStatus +
                ", auditUser=" + auditUser +
                ", auditTime=" + auditTime +
                ", auditRemark=" + auditRemark +
                ", certificateNo=" + certificateNo +
                ", claimStatus=" + claimStatus +
                ", claimerId=" + claimerId +
                ", claimTime=" + claimTime +
                ", createTime=" + createTime +
                ", updateTime=" + updateTime +
                '}';
    }
}
