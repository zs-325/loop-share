package com.csu.loop.config;

import java.util.Arrays;
import java.util.List;

/**
 * 积分规则内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，由 {@code CreditService} 按
 * {@code reasonType} 取分值，供积分变动与后台展示统一引用。</p>
 *
 * <p>分值来自《需求详细设计文档（DDD）》五（五）：发布 +2、完成流转 +5、
 * 获得好评 +3、爽约 -10、举报核实 -15、捐赠成功 +8、归还完成 +3。</p>
 *
 * <p>数据库 {@code credit_log.reason_type} 存的是这里的 {@link #getType()}；
 * 其中「超时违约」与「爽约」共用同一分值语义，故 type 与 noShow 对齐。</p>
 */
public enum CreditRule {

    /** 发布物品 */
    PUBLISH("publish", "发布物品", 2),
    /** 完成流转 */
    FINISH("finish", "完成流转", 5),
    /** 获得好评 */
    GOOD_REVIEW("good_review", "获得好评", 3),
    /** 爽约 */
    NO_SHOW("no_show", "爽约", -10),
    /** 举报核实 */
    REPORT_VALID("report_valid", "举报核实", -15),
    /** 捐赠成功 */
    DONATION("donation", "捐赠成功", 8),
    /** 归还完成 */
    RENT_FINISH("rent_finish", "归还完成", 3);

    /** 存库用的规则类型 */
    private final String type;

    /** 展示用名称 */
    private final String label;

    /** 分值：正加负减 */
    private final int score;

    CreditRule(String type, String label, int score) {
        this.type = type;
        this.label = label;
        this.score = score;
    }

    public String getType() {
        return type;
    }

    public String getLabel() {
        return label;
    }

    public int getScore() {
        return score;
    }

    /** 全部规则，供后台规则展示使用。 */
    public static List<CreditRule> all() {
        return Arrays.asList(values());
    }

    /**
     * 按规则类型取分值。
     *
     * @param type 规则类型（如 publish）
     * @return 对应分值；类型不存在时返回 0，调用方不应依赖未登记的类型
     */
    public static int scoreOf(String type) {
        return Arrays.stream(values())
                .filter(e -> e.type.equals(type))
                .mapToInt(CreditRule::getScore)
                .findFirst()
                .orElse(0);
    }
}
