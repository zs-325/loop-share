package com.csu.loop.config;

import java.util.Arrays;
import java.util.List;

/**
 * 校内自提点内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，供预约页与发布页「面交点」，
 * 以及检索筛选的下拉、Service 的业务校验统一引用。</p>
 *
 * <p>数据库 {@code item.trade_place}、{@code exchange_order.appoint_place}
 * 存的是这里的 {@link #getValue()} 字符串。</p>
 */
public enum PickupPlace {

    /** 图书馆一楼大厅 */
    LIBRARY("图书馆一楼大厅"),
    /** 一食堂门口 */
    CANTEEN_ONE("一食堂门口"),
    /** 二食堂门口 */
    CANTEEN_TWO("二食堂门口"),
    /** 菜鸟驿站 */
    CAINIAO("菜鸟驿站");

    /** 存库与展示用的取值 */
    private final String value;

    PickupPlace(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /** 全部取值，供下拉直接使用。 */
    public static List<String> valueList() {
        return Arrays.stream(values()).map(PickupPlace::getValue).toList();
    }

    /** 校验一个取值是否合法。 */
    public static boolean isValid(String value) {
        return value != null && Arrays.stream(values()).anyMatch(e -> e.value.equals(value));
    }
}
