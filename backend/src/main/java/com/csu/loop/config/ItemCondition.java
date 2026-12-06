package com.csu.loop.config;

import java.util.Arrays;
import java.util.List;

/**
 * 物品成色内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，供发布页与检索筛选的下拉、
 * 以及 Service 的业务校验统一引用。</p>
 *
 * <p>数据库 {@code item.condition_level} 存的是这里的 {@link #getValue()} 字符串。</p>
 */
public enum ItemCondition {

    /** 全新未拆封 */
    BRAND_NEW("全新"),
    /** 几乎全新，仅拆封未使用 */
    ALMOST_NEW("几乎全新"),
    /** 轻微使用痕迹 */
    LIGHTLY_USED("轻微使用"),
    /** 明显使用痕迹 */
    WELL_USED("明显使用");

    /** 存库与展示用的取值 */
    private final String value;

    ItemCondition(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /** 全部取值，供发布页下拉直接使用。 */
    public static List<String> valueList() {
        return Arrays.stream(values()).map(ItemCondition::getValue).toList();
    }

    /** 校验一个取值是否合法，业务校验用。 */
    public static boolean isValid(String value) {
        return value != null && Arrays.stream(values()).anyMatch(e -> e.value.equals(value));
    }
}
