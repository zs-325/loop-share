package com.csu.loop.dto;

import java.time.LocalDateTime;

/**
 * 流转单约定面交入参：1已确认 → 2待面交 时提交。
 */
public class OrderAppointDTO {

    /** 流转单 id */
    private Integer id;

    /** 预约面交时间 */
    private LocalDateTime appointTime;

    /** 预约面交地点（内置枚举取值） */
    private String appointPlace;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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
