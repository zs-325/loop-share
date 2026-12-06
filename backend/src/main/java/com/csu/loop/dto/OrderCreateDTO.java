package com.csu.loop.dto;

import java.time.LocalDateTime;

/**
 * 流转单创建入参。
 *
 * <p>{@code trade_mode} 不由前端传入，而是取目标物品 {@code item.trade_mode}，
 * 避免前端伪造模式绕过校验。</p>
 */
public class OrderCreateDTO {

    /** 目标物品 id（必填） */
    private Integer itemId;

    /** 交换模式下换出的物品 id（交换模式必填，须为本人名下在售物品） */
    private Integer offerItemId;

    /** 预约面交时间（可空，确认后由 appoint 补充） */
    private LocalDateTime appointTime;

    /** 预约面交地点（可空，取值同 item.trade_place） */
    private String appointPlace;

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getOfferItemId() {
        return offerItemId;
    }

    public void setOfferItemId(Integer offerItemId) {
        this.offerItemId = offerItemId;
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
}
