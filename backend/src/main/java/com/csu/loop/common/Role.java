package com.csu.loop.common;

/**
 * 用户角色常量与首页映射。
 *
 * <p>三类角色的取值与登录后首页集中在这里，业务代码<b>禁止写裸字符串</b>
 * （如 "admin"），一律引用本类常量。角色取值与 {@code user.role} 字段一致。</p>
 */
public enum Role {

    /** 平台管理员 */
    ADMIN("admin", "/admin/index"),
    /** 公益社团 */
    CLUB("club", "/club/donation"),
    /** 学生 */
    STUDENT("student", "/item/list");

    /** 存库与令牌中的角色值 */
    private final String code;

    /** 登录后跳转的首页地址 */
    private final String homePath;

    Role(String code, String homePath) {
        this.code = code;
        this.homePath = homePath;
    }

    public String getCode() {
        return code;
    }

    public String getHomePath() {
        return homePath;
    }

    /**
     * 按角色值取登录后首页地址。
     *
     * @param code 角色值（admin / club / student）
     * @return 首页地址；未知角色返回学生首页作为兜底
     */
    public static String homePathOf(String code) {
        for (Role role : values()) {
            if (role.code.equals(code)) {
                return role.homePath;
            }
        }
        return STUDENT.homePath;
    }
}
