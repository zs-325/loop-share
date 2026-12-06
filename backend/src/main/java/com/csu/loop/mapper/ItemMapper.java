package com.csu.loop.mapper;

import com.csu.loop.entity.Item;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 闲置物品表（{@code item}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/ItemMapper.xml。</p>
 */
public interface ItemMapper {

    /** 按主键查询，查不到返回 null。 */
    Item selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<Item> selectPage(Item condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(Item entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(Item entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

    /**
     * 同类在售均价：统计同分类下 status=1、未删除且 price&gt;0 的物品均价。
     *
     * @param categoryId 分类 id
     * @param excludeId  需排除的物品 id（编辑时排除自身），可传 null
     * @return 均价；无样本返回 null
     */
    BigDecimal selectAvgPrice(@Param("categoryId") Integer categoryId,
                              @Param("excludeId") Integer excludeId);

    /**
     * 同类在售样本数：与 {@link #selectAvgPrice} 同口径的计数，用于判断样本是否不足。
     *
     * @param categoryId 分类 id
     * @param excludeId  需排除的物品 id，可传 null
     * @return 样本数
     */
    int countByCategory(@Param("categoryId") Integer categoryId,
                        @Param("excludeId") Integer excludeId);

    /**
     * 某账号在售物品数：status in (0待审核,1在售,2锁定) 且未删除。
     *
     * @param ownerId   发布人 id
     * @param excludeId 需排除的物品 id（编辑时排除自身），可传 null
     * @return 在售计数
     */
    int countOnSale(@Param("ownerId") Integer ownerId,
                    @Param("excludeId") Integer excludeId);

    /**
     * 条件更新状态：仅当当前状态等于 from 且未删除时才置为 to，保证并发安全与不越级流转。
     *
     * @param id   物品 id
     * @param from 期望的当前状态
     * @param to   目标状态
     * @return 影响行数：0 表示状态已被他人改变或不满足条件
     */
    int updateStatus(@Param("id") Integer id,
                     @Param("from") Integer from,
                     @Param("to") Integer to);

}
