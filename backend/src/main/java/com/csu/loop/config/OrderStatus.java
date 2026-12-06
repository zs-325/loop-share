package com.csu.loop.config;

import java.util.Arrays;

/**
 * 流转单状态内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，供流转单状态流转校验与列表展示统一引用。
 * 数据库 {@code exchange_order.order_status} 存的是这里的 {@link #getCode()}。</p>
 *
 * <p><b>状态只能经 {@code OrderService} 修改</b>，合法边（from → to）集中在
 * {@link OrderStateMachine#canTransit(Integer, Integer)} 判定，业务代码不写裸数字，
 * 也不在 Controller 里直接改状态。</p>
 */
public enum OrderStatus {

    /** 待确认：下单后默认状态，等待对方确认 */
    PENDING_CONFIRM(0, "待确认"),
    /** 已确认：对方已确认，等待约定面交 */
    CONFIRMED(1, "已确认"),
    /** 待面交：已约定面交时间与地点 */
    WAIT_FACE(2, "待面交"),
    /** 已完成：一次流转正常结束 */
    FINISHED(3, "已完成"),
    /** 已取消：异常结束，物品解锁回在售 */
    CANCELED(4, "已取消"),
    /** 已违约：异常结束，物品解锁回在售 */
    BREACHED(5, "已违约");

    /** 存库与流转用的状态码 */
    private final int code;

    /** 展示用名称 */
    private final String label;

    OrderStatus(int code, String label) {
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

    /** 按状态码取枚举；非法返回 null。 */
    public static OrderStatus codeOf(Integer code) {
        if (code == null) {
            return null;
        }
        for (OrderStatus e : values()) {
            if (e.code == code) {
                return e;
            }
        }
        return null;
    }
}
