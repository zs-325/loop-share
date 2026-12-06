package com.csu.loop.config;

/**
 * 流转单状态机：集中定义 {@code exchange_order.order_status} 的全部合法迁移边。
 *
 * <p>业务代码只引用本类判定，<b>不写裸数字</b>；越级流转（如 0 → 2）一律非法。
 * 订单状态的实际写入由 {@code OrderService} 用条件更新（from 匹配才生效）保证并发安全，
 * 本类只负责「这条边是否被允许」。</p>
 *
 * <p>状态取自 {@link OrderStatus}：0待确认 1已确认 2待面交 3已完成 4已取消 5已违约。</p>
 */
public final class OrderStateMachine {

    /** 工具类，禁止实例化 */
    private OrderStateMachine() {
    }

    /**
     * 状态流转是否合法（合法边白名单）。
     *
     * <p>合法边：</p>
     * <ul>
     *   <li>正向相邻：0→1 确认、1→2 预约面交、2→3 完成；</li>
     *   <li>异常分支：0→4、1→4、2→4 取消；1→5、2→5 违约；</li>
     * </ul>
     * 其余（含任何越级，如 0→2、1→3）均返回 false。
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
        if (f == OrderStatus.PENDING_CONFIRM.getCode()) {
            return t == OrderStatus.CONFIRMED.getCode() || t == OrderStatus.CANCELED.getCode();
        }
        if (f == OrderStatus.CONFIRMED.getCode()) {
            return t == OrderStatus.WAIT_FACE.getCode() || t == OrderStatus.CANCELED.getCode()
                    || t == OrderStatus.BREACHED.getCode();
        }
        if (f == OrderStatus.WAIT_FACE.getCode()) {
            return t == OrderStatus.FINISHED.getCode() || t == OrderStatus.CANCELED.getCode()
                    || t == OrderStatus.BREACHED.getCode();
        }
        // 3/4/5 均为终态，不可再流转
        return false;
    }

    /**
     * 是否为终态：已完成 / 已取消 / 已违约。终态订单不可再流转。
     *
     * @param code 状态码
     * @return 终态返回 true
     */
    public static boolean isTerminal(Integer code) {
        if (code == null) {
            return false;
        }
        return code == OrderStatus.FINISHED.getCode()
                || code == OrderStatus.CANCELED.getCode()
                || code == OrderStatus.BREACHED.getCode();
    }

    /**
     * 流转到目标状态时是否需要解锁物品。
     *
     * <p>取消（4）与违约（5）属于异常结束，需把本单锁定的物品成对解锁回在售；
     * 完成（3）物品直接进入已完成终态，无需解锁。</p>
     *
     * @param to 目标状态
     * @return 需要解锁返回 true
     */
    public static boolean requiresUnlock(Integer to) {
        return to != null && (to == OrderStatus.CANCELED.getCode()
                || to == OrderStatus.BREACHED.getCode());
    }
}
