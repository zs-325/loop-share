package com.csu.loop.config;

import java.util.Arrays;
import java.util.List;

/**
 * 技能熟练度内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，供技能发布页的下拉与检索筛选、
 * 以及 Service 的业务校验统一引用。</p>
 *
 * <p>数据库 {@code skill.level} 存的是这里的 {@link #getValue()} 字符串。</p>
 */
public enum SkillLevel {

    /** 入门 */
    BEGINNER("入门"),
    /** 熟练 */
    SKILLED("熟练"),
    /** 精通 */
    EXPERT("精通");

    /** 存库与展示用的取值 */
    private final String value;

    SkillLevel(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /** 全部取值，供发布页下拉直接使用。 */
    public static List<String> valueList() {
        return Arrays.stream(values()).map(SkillLevel::getValue).toList();
    }

    /** 校验一个取值是否合法。 */
    public static boolean isValid(String value) {
        return value != null && Arrays.stream(values()).anyMatch(e -> e.value.equals(value));
    }
}
