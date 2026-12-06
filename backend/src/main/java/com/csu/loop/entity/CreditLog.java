package com.csu.loop.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 诚信积分流水表实体，对应表 {@code credit_log}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class CreditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 用户id */
    private Integer userId;

    /** 变动值，正加负减 */
    private Integer changeValue;

    /** 积分规则类型 */
    private String reasonType;

    /** 关联业务单号 */
    private Integer refId;

    /** 变动说明 */
    private String remark;

    /** 发生时间 */
    private LocalDateTime createTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getChangeValue() {
        return changeValue;
    }

    public void setChangeValue(Integer changeValue) {
        this.changeValue = changeValue;
    }

    public String getReasonType() {
        return reasonType;
    }

    public void setReasonType(String reasonType) {
        this.reasonType = reasonType;
    }

    public Integer getRefId() {
        return refId;
    }

    public void setRefId(Integer refId) {
        this.refId = refId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "CreditLog{" +
                "id=" + id +
                ", userId=" + userId +
                ", changeValue=" + changeValue +
                ", reasonType=" + reasonType +
                ", refId=" + refId +
                ", remark=" + remark +
                ", createTime=" + createTime +
                '}';
    }
}
