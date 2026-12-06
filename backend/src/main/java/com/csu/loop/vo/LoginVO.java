package com.csu.loop.vo;

import java.io.Serializable;

/**
 * 登录成功返回体。
 *
 * <p>前端拿到后保存 token，并按 homePath 跳转对应首页。</p>
 */
public class LoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 访问令牌，后续请求放请求头 Authorization */
    private String token;
    /** 用户 id */
    private Integer userId;
    /** 角色：admin / club / student */
    private String role;
    /** 所在校区 */
    private String campus;
    /** 诚信积分 */
    private Integer creditScore;
    /** 登录后应跳转的首页地址 */
    private String homePath;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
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

    public Integer getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(Integer creditScore) {
        this.creditScore = creditScore;
    }

    public String getHomePath() {
        return homePath;
    }

    public void setHomePath(String homePath) {
        this.homePath = homePath;
    }
}
