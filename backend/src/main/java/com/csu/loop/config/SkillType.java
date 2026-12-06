package com.csu.loop.config;

import java.util.Arrays;

/**
 * 技能类型内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，供技能发布页的下拉与
 * Service 的业务校验统一引用。</p>
 *
 * <p>数据库 {@code skill.skill_type} 存的是这里的 {@link #getCode()}。</p>
 */
public enum SkillType {

    /** 我能提供：本人可教别人的技能 */
    OFFER(1, "我能提供"),
    /** 我需要：本人想学的技能 */
    NEED(2, "我需要");

    /** 存库用的类型码 */
    private final int code;

    /** 展示用名称 */
    private final String label;

    SkillType(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** 是否为合法类型码。 */
    public static boolean isValid(Integer code) {
        return code != null && Arrays.stream(values()).anyMatch(e -> e.code == code);
    }

    /** 按类型码取枚举；非法返回 null。 */
    public static SkillType codeOf(Integer code) {
        if (code == null) {
            return null;
        }
        for (SkillType e : values()) {
            if (e.code == code) {
                return e;
            }
        }
        return null;
    }
}
