package com.csu.loop.config;

import java.util.Arrays;
import java.util.List;

/**
 * 物品状态内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，供状态流转校验与列表展示统一引用。
 * 数据库 {@code item.status} 存的是这里的 {@link #getCode()}。</p>
 *
 * <p><b>状态只能经 {@code ItemService.transit(id, from, to)} 修改</b>，
 * 合法边（from → to）集中在本类 {@link #canTransit(Integer, Integer)} 判定，
 * 业务代码不写裸数字，也不在 Controller 里直接改 status。</p>
 */
public enum ItemStatus {

    /** 待审核：新发布默认状态，不出现在公开列表 */
    PENDING(0, "待审核"),
    /** 在售：审核通过后出现在公开列表 */
    ON_SALE(1, "在售"),
    /** 锁定：已被下单占用，不可再被他人下单 */
    LOCKED(2, "锁定"),
    /** 已完成：一次流转已结束 */
    FINISHED(3, "已完成"),
    /** 已下架：物主主动下架 */
    OFF_SHELF(4, "已下架");

    /** 存库与流转用的状态码 */
    private final int code;

    /** 展示用名称 */
    private final String label;

    ItemStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** 是否为合法状态码。 */
    public static boolean isValid(Integer code) {
        return code != null && Arrays.stream(values()).anyMatch(e -> e.code == code);
    }

    /**
     * 状态流转是否合法（合法边白名单）。
     *
     * <p>合法边：</p>
     * <ul>
     *   <li>0→1 审核通过上架；0→4 审核驳回下架（管理员）</li>
     *   <li>1→2 下单锁定；2→1 取消/超时解锁</li>
     *   <li>1→3 完成流转；2→3 完成流转</li>
     *   <li>1→4 物主下架；4→1 物主重新上架</li>
     * </ul>
     *
     * @param from 当前状态
     * @param to   目标状态
     * @return 该迁移是否在允许的边集合内
     */
    public static boolean canTransit(Integer from, Integer to) {
        if (from == null || to == null) {
            return false;
        }
        int f = from;
        int t = to;
        return (f == PENDING.code && (t == ON_SALE.code || t == OFF_SHELF.code))
                || (f == ON_SALE.code && (t == LOCKED.code || t == FINISHED.code
                        || t == OFF_SHELF.code))
                || (f == LOCKED.code && (t == ON_SALE.code || t == FINISHED.code))
                || (f == OFF_SHELF.code && t == ON_SALE.code);
    }

    /**
     * 计入「同一账号在售上限」的状态集合。
     *
     * <p>待审核、在售、锁定三种都还占用名额，故发布计数时都算在内。</p>
     */
    public static List<Integer> onSaleCodes() {
        return List.of(PENDING.code, ON_SALE.code, LOCKED.code);
    }
}
