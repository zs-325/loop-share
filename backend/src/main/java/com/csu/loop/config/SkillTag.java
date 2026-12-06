package com.csu.loop.config;

import java.util.Arrays;
import java.util.List;

/**
 * 技能标签内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，供技能发布页的下拉与
 * Service 的业务校验统一引用。</p>
 *
 * <p>数据库 {@code skill.skill_name} 存的是这里的 {@link #getValue()} 字符串。</p>
 */
public enum SkillTag {

    /** 学业辅导类 */
    TUTORING("课程辅导"),
    /** 编程类 */
    PROGRAMMING("编程开发"),
    /** 语言类 */
    LANGUAGE("语言交换"),
    /** 文体类 */
    SPORTS("运动健身"),
    /** 艺术类 */
    ART("音乐美术"),
    /** 生活类 */
    LIFE("生活技能");

    /** 存库与展示用的取值 */
    private final String value;

    SkillTag(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /** 全部取值，供下拉直接使用。 */
    public static List<String> valueList() {
        return Arrays.stream(values()).map(SkillTag::getValue).toList();
    }

    /** 校验一个取值是否合法。 */
    public static boolean isValid(String value) {
        return value != null && Arrays.stream(values()).anyMatch(e -> e.value.equals(value));
    }
}
