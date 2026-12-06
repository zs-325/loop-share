package com.csu.loop.security;

import java.io.Serializable;

/**
 * 当前登录用户。
 *
 * <p>作为令牌的载荷、Redis 的缓存值，以及 Spring Security {@code SecurityContext}
 * 中 {@code Authentication} 的 principal。只承载登录态需要的最小字段：</p>
 * <ul>
 *   <li>{@code userId} —— 用户主键；</li>
 *   <li>{@code role} —— 角色：admin / club / student；</li>
 *   <li>{@code campus} —— 所在校区，用于按校区做数据隔离与推荐；</li>
 *   <li>{@code authStatus} —— 校园认证状态：0未认证 1已认证 2驳回，
 *       供「未认证不可发布」判定直接读取，无需再查库。</li>
 * </ul>
 *
 * <p>不含密码等敏感字段；令牌载荷会被 Base64 编码而非加密，故此处只放非敏感信息。</p>
 */
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户 id */
    private Integer userId;

    /** 角色：admin / club / student */
    private String role;

    /** 所在校区 */
    private String campus;

    /** 校园认证状态：0未认证 1已认证 2驳回 */
    private Integer authStatus;

    public LoginUser() {
    }

    public LoginUser(Integer userId, String role, String campus) {
        this(userId, role, campus, null);
    }

    public LoginUser(Integer userId, String role, String campus, Integer authStatus) {
        this.userId = userId;
        this.role = role;
        this.campus = campus;
        this.authStatus = authStatus;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getCampus() {
        return campus;
    }

    public void setCampus(String campus) {
        this.campus = campus;
    }

    public Integer getAuthStatus() {
        return authStatus;
    }

    public void setAuthStatus(Integer authStatus) {
        this.authStatus = authStatus;
    }

    @Override
    public String toString() {
        return "LoginUser{userId=" + userId + ", role=" + role + ", campus=" + campus
                + ", authStatus=" + authStatus + '}';
    }
}
