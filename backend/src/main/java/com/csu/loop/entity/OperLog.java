package com.csu.loop.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作审计日志实体，对应表 {@code oper_log}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class OperLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 操作人id */
    private Integer userId;

    /** 操作账号 */
    private String userName;

    /** 操作角色 */
    private String role;

    /** 操作类型 */
    private String operType;

    /** 操作描述 */
    private String operDesc;

    /** 操作时间 */
    private LocalDateTime operTime;

    /** 客户端ip */
    private String ipAddress;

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

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getOperType() {
        return operType;
    }

    public void setOperType(String operType) {
        this.operType = operType;
    }

    public String getOperDesc() {
        return operDesc;
    }

    public void setOperDesc(String operDesc) {
        this.operDesc = operDesc;
    }

    public LocalDateTime getOperTime() {
        return operTime;
    }

    public void setOperTime(LocalDateTime operTime) {
        this.operTime = operTime;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    @Override
    public String toString() {
        return "OperLog{" +
                "id=" + id +
                ", userId=" + userId +
                ", userName=" + userName +
                ", role=" + role +
                ", operType=" + operType +
                ", operDesc=" + operDesc +
                ", operTime=" + operTime +
                ", ipAddress=" + ipAddress +
                '}';
    }
}
