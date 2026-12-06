package com.csu.loop.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 捐赠记录出参。
 *
 * <p>在捐赠记录基础上补充物品标题/封面与捐赠人、社团名称，供列表与凭证展示。</p>
 */
public class DonationVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 捐赠记录 id */
    private Integer id;
    /** 捐赠物品 id */
    private Integer itemId;
    /** 物品标题 */
    private String itemTitle;
    /** 物品封面图路径 */
    private String coverUrl;
    /** 捐赠人 id */
    private Integer donorId;
    /** 捐赠人姓名 */
    private String donorName;
    /** 接收社团用户 id */
    private Integer clubId;
    /** 接收社团名称 */
    private String clubName;
    /** 审核状态：0待审核 1通过 2驳回 */
    private Integer auditStatus;
    /** 审核意见 */
    private String auditRemark;
    /** 捐赠凭证编号 */
    private String certificateNo;
    /** 领取状态：0待领取 1已领取 */
    private Integer claimStatus;
    /** 领取人 id */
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

    public String getItemTitle() {
        return itemTitle;
    }

    public void setItemTitle(String itemTitle) {
        this.itemTitle = itemTitle;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public Integer getDonorId() {
        return donorId;
    }

    public void setDonorId(Integer donorId) {
        this.donorId = donorId;
    }

    public String getDonorName() {
        return donorName;
    }

    public void setDonorName(String donorName) {
        this.donorName = donorName;
    }

    public Integer getClubId() {
        return clubId;
    }

    public void setClubId(Integer clubId) {
        this.clubId = clubId;
    }

    public String getClubName() {
        return clubName;
    }

    public void setClubName(String clubName) {
        this.clubName = clubName;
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
}
