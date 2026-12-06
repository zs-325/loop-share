package com.csu.loop.dto;

/**
 * 登录入参。
 *
 * <p>只含字段与校验注解，校内不做业务判断。</p>
 */
public class LoginDTO {

    private String username;
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
