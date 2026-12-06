package com.csu.loop.service;

import com.csu.loop.dto.OrderAppointDTO;
import com.csu.loop.dto.OrderCloseDTO;
import com.csu.loop.dto.OrderCreateDTO;

import java.time.LocalDateTime;

/**
 * 流转单服务：下单、状态推进、结束与物品解锁。
 *
 * <p><b>状态只能经本服务修改</b>，合法边集中在
 * {@link com.csu.loop.config.OrderStateMachine} 判定；Controller 只转发、不直接改状态，
 * 也不碰 Mapper。物品的锁定 / 解锁统一委托给 {@link ItemService}。</p>
 */
public interface OrderService {

    /**
     * 下单：创建流转单并锁定相关物品。
     *
     * <p>寄售/租赁/借用只传 {@code itemId}；交换模式必须传 {@code offerItemId}，
     * 且该物品属于发起人、状态为在售。目标物品与交换物品在同一事务内一并锁定，
     * 任一被抢先（{@link com.csu.loop.common.ErrorCode#ITEM_TAKEN}）整体回滚。</p>
     *
     * @param dto 下单入参
     * @return 流转单 id
     */
    Integer create(OrderCreateDTO dto);

    /**
     * 技能互换下单：生成一张无物品的流转单（{@code trade_mode=skill}，
     * {@code item_id} 与 {@code offer_item_id} 均为空）。
     *
     * <p>技能单不涉及物品，故不锁定任何物品；单号与核销码照常生成，后续交付
     * 复用「确认 → 预约面交 → 核销完成」链路。</p>
     *
     * @param fromUserId   邀约发起方（技能提供方）
     * @param toUserId     接受方（技能需求方）
     * @param appointTime  预约面交时间（可空）
     * @param appointPlace 预约面交地点（可空，取值同 item.trade_place）
     * @return 流转单 id
     */
    Integer createSkillOrder(Integer fromUserId, Integer toUserId,
                             LocalDateTime appointTime, String appointPlace);

    /**
     * 确认：0待确认 → 1已确认。
     *
     * @param id 流转单 id
     */
    void confirm(Integer id);

    /**
     * 约定面交：1已确认 → 2待面交，写入面交时间与地点。
     *
     * @param dto 流转单 id 与面交信息
     */
    void appoint(OrderAppointDTO dto);

    /**
     * 完成：2待面交 → 3已完成，物品置已完成。
     *
     * @param id 流转单 id
     */
    void finish(Integer id);

    /**
     * 取消：当前状态 → 4已取消，成对解锁物品。
     *
     * @param dto 流转单 id 与取消原因
     */
    void cancel(OrderCloseDTO dto);

    /**
     * 违约：1已确认 / 2待面交 → 5已违约，成对解锁物品。
     *
     * @param dto 流转单 id 与违约原因
     */
    void breach(OrderCloseDTO dto);

    /**
     * 成对解锁本单涉及的物品（目标物品 + 交换物品），恢复为在售。
     *
     * <p>取消、违约、超时三条结束路径共用本方法，保证物品成对解锁、不留悬挂锁定。</p>
     *
     * @param orderId 流转单 id
     */
    void unlockItems(Integer orderId);

    /**
     * 关闭超时未确认（0待确认）的流转单：置为已取消并解锁物品。
     *
     * <p>供定时任务周期调用。</p>
     *
     * @return 本次关闭的单数
     */
    int closeTimeoutOrders();
}
