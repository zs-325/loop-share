package com.csu.loop.dto;

/**
 * 流转单结束入参：取消（→4）与违约（→5）共用。
 */
public class OrderCloseDTO {

    /** 流转单 id */
    private Integer id;

    /** 取消或违约原因 */
    private String closeReason;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCloseReason() {
        return closeReason;
    }

    public void setCloseReason(String closeReason) {
        this.closeReason = closeReason;
    }
}
