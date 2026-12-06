package com.csu.loop.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 流转单表实体，对应表 {@code exchange_order}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class ExchangeOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 流转单号 */
    private String orderNo;

    /** 目标物品id */
    private Integer itemId;

    /** 发起方id */
    private Integer fromUserId;

    /** 物品所有者id */
    private Integer toUserId;

    /** 流转模式：exchange/consign/rent/borrow/skill */
    private String tradeMode;

    /** 交换模式下换出的物品id */
    private Integer offerItemId;

    /** 状态：0待确认 1已确认 2待面交 3已完成 4已取消 5已违约 6租用中 7归还中 8已归还 */
    private Integer orderStatus;

    /** 租期天数 */
    private Integer rentDays;

    /** 租金合计 */
    private BigDecimal rentTotal;

    /** 损坏赔偿金额 */
    private BigDecimal damageFee;

    /** 预约面交时间 */
    private LocalDateTime appointTime;

    /** 预约面交地点 */
    private String appointPlace;

    /** 核销码 */
    private String verifyCode;

    /** 完成时间 */
    private LocalDateTime finishTime;

    /** 取消或违约原因 */
    private String closeReason;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getFromUserId() {
        return fromUserId;
    }

    public void setFromUserId(Integer fromUserId) {
        this.fromUserId = fromUserId;
    }

    public Integer getToUserId() {
        return toUserId;
    }

    public void setToUserId(Integer toUserId) {
        this.toUserId = toUserId;
    }

    public String getTradeMode() {
        return tradeMode;
    }

    public void setTradeMode(String tradeMode) {
        this.tradeMode = tradeMode;
    }

    public Integer getOfferItemId() {
        return offerItemId;
    }

    public void setOfferItemId(Integer offerItemId) {
        this.offerItemId = offerItemId;
    }

    public Integer getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(Integer orderStatus) {
        this.orderStatus = orderStatus;
    }

    public Integer getRentDays() {
        return rentDays;
    }

    public void setRentDays(Integer rentDays) {
        this.rentDays = rentDays;
    }

    public BigDecimal getRentTotal() {
        return rentTotal;
    }

    public void setRentTotal(BigDecimal rentTotal) {
        this.rentTotal = rentTotal;
    }

    public BigDecimal getDamageFee() {
        return damageFee;
    }

    public void setDamageFee(BigDecimal damageFee) {
        this.damageFee = damageFee;
    }

    public LocalDateTime getAppointTime() {
        return appointTime;
    }

    public void setAppointTime(LocalDateTime appointTime) {
        this.appointTime = appointTime;
    }

    public String getAppointPlace() {
        return appointPlace;
    }

    public void setAppointPlace(String appointPlace) {
        this.appointPlace = appointPlace;
    }

    public String getVerifyCode() {
        return verifyCode;
    }

    public void setVerifyCode(String verifyCode) {
        this.verifyCode = verifyCode;
    }

    public LocalDateTime getFinishTime() {
        return finishTime;
    }

    public void setFinishTime(LocalDateTime finishTime) {
        this.finishTime = finishTime;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public void setCloseReason(String closeReason) {
        this.closeReason = closeReason;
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
        return "ExchangeOrder{" +
                "id=" + id +
                ", orderNo=" + orderNo +
                ", itemId=" + itemId +
                ", fromUserId=" + fromUserId +
                ", toUserId=" + toUserId +
                ", tradeMode=" + tradeMode +
                ", offerItemId=" + offerItemId +
                ", orderStatus=" + orderStatus +
                ", rentDays=" + rentDays +
                ", rentTotal=" + rentTotal +
                ", damageFee=" + damageFee +
                ", appointTime=" + appointTime +
                ", appointPlace=" + appointPlace +
                ", verifyCode=" + verifyCode +
                ", finishTime=" + finishTime +
                ", closeReason=" + closeReason +
                ", createTime=" + createTime +
                ", updateTime=" + updateTime +
                '}';
    }
}
