package com.csu.loop.config;

import java.util.Arrays;
import java.util.List;

/**
 * 物品流转模式内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，供发布页下拉与 Service 校验统一引用。
 * 数据库 {@code item.trade_mode} 存的是这里的 {@link #getValue()}。</p>
 */
public enum TradeMode {

    /** 交换：以物换物，填期望交换的物品 */
    EXCHANGE("exchange", "交换"),
    /** 寄售：定价出售，填 price */
    CONSIGN("consign", "寄售"),
    /** 租赁：按时长收租，填 daily_rent 与 max_rent_days */
    RENT("rent", "租赁"),
    /** 借用：免费借用，无价格字段要求 */
    BORROW("borrow", "借用"),
    /** 技能互换：以技能换技能，无物品，item_id 与 offer_item_id 为空 */
    SKILL("skill", "技能互换");

    /** 存库用的取值 */
    private final String value;

    /** 展示用名称 */
    private final String label;

    TradeMode(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    /** 全部取值，供发布页下拉直接使用。 */
    public static List<String> valueList() {
        return Arrays.stream(values()).map(TradeMode::getValue).toList();
    }

    /** 校验一个取值是否合法。 */
    public static boolean isValid(String value) {
        return value != null && Arrays.stream(values()).anyMatch(e -> e.value.equals(value));
    }

    /** 是否为租赁模式（决定是否校验 daily_rent 与 max_rent_days）。 */
    public static boolean isRent(String value) {
        return RENT.value.equals(value);
    }

    /** 是否为寄售模式（决定是否校验 price 与同类均价上限）。 */
    public static boolean isConsign(String value) {
        return CONSIGN.value.equals(value);
    }

    /** 是否为交换模式（决定下单时是否必须提供 offer_item_id）。 */
    public static boolean isExchange(String value) {
        return EXCHANGE.value.equals(value);
    }

    /** 是否为技能互换模式（无物品，item_id 与 offer_item_id 为空）。 */
    public static boolean isSkill(String value) {
        return SKILL.value.equals(value);
    }
}
