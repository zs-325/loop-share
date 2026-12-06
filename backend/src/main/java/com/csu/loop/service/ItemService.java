package com.csu.loop.service;

import com.csu.loop.common.PageResult;
import com.csu.loop.dto.ItemSaveDTO;
import com.csu.loop.dto.ItemStatusDTO;
import com.csu.loop.query.ItemQuery;
import com.csu.loop.vo.ItemVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 闲置物品服务：发布/编辑、状态流转、上下架、逻辑删除、我的发布。
 *
 * <p><b>状态只能经 {@link #transit(Integer, Integer, Integer)} 修改</b>，
 * 该方法是全项目改 {@code item.status} 的唯一入口；Controller 不直接改状态。</p>
 */
public interface ItemService {

    /**
     * 发布 / 编辑物品（带 id 编辑、不带新增），图片随表单一并提交。
     *
     * <p>新增置 status=0（待审核）；编辑保留原状态，图片整体替换（先清后插）。</p>
     *
     * @param dto    表单字段
     * @param images 图片（1~5 张，第一张作封面）
     * @return 物品 id
     */
    Integer save(ItemSaveDTO dto, List<MultipartFile> images);

    /**
     * 上下架：上架（4→1）、下架（1→4），内部走 {@link #transit}。
     *
     * @param dto 物品 id 与目标状态（1 上架 / 4 下架）
     */
    void changeStatus(ItemStatusDTO dto);

    /**
     * 逻辑删除：置 is_deleted=1，并清理该物品的图片目录；数据库记录保留。
     *
     * @param id 物品 id
     */
    void delete(Integer id);

    /**
     * 我发布的物品，按状态筛选、分页（每页 12 条）。
     *
     * @param query 状态筛选与页码
     * @return 分页结果
     */
    PageResult<ItemVO> my(ItemQuery query);

    /**
     * 状态流转：唯一改状态入口，校验合法边 + 权限 + 并发（条件更新）。
     *
     * <p>权限：from=0 的审核边（0→1、0→4）归管理员；其余边归物主本人。</p>
     *
     * @param id   物品 id
     * @param from 期望的当前状态
     * @param to   目标状态
     */
    void transit(Integer id, Integer from, Integer to);

    /**
     * 下单锁定：把在售（1）物品置为锁定（2），供流转单下单调用。
     *
     * <p>与 {@link #transit} 的区别：不做归属校验（下单时目标物品属于对方、交换物品
     * 属于发起人，归属已在 OrderService 校验），只做状态机校验与条件更新。
     * 条件更新影响 0 行说明已被他人抢先，抛 {@link com.csu.loop.common.ErrorCode#ITEM_TAKEN}。</p>
     *
     * @param id 物品 id
     */
    void lockForOrder(Integer id);

    /**
     * 下单解锁：把锁定（2）物品恢复为在售（1），供取消 / 违约 / 超时关单成对解锁调用。
     *
     * <p>不做归属校验；物品已非锁定状态时静默跳过（幂等），避免重复解锁报错。</p>
     *
     * @param id 物品 id
     */
    void unlockForOrder(Integer id);

    /**
     * 完成流转：把锁定（2）物品置为已完成（3），供流转单确认收货调用。
     *
     * <p>不做归属校验；物品已非锁定状态时静默跳过（幂等）。</p>
     *
     * @param id 物品 id
     */
    void completeForOrder(Integer id);
}
