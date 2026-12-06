package com.csu.loop.mapper;

import com.csu.loop.entity.ExchangeOrder;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 流转单表（{@code exchange_order}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/ExchangeOrderMapper.xml。</p>
 */
public interface ExchangeOrderMapper {

    /** 按主键查询，查不到返回 null。 */
    ExchangeOrder selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<ExchangeOrder> selectPage(ExchangeOrder condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(ExchangeOrder entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(ExchangeOrder entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

    /**
     * 条件更新状态：仅当当前状态等于 from 时才置为 to，保证并发安全与不越级流转。
     *
     * @param id   流转单 id
     * @param from 期望的当前状态
     * @param to   目标状态
     * @return 影响行数：0 表示状态已被他人改变或不满足条件
     */
    int updateStatus(@Param("id") Integer id,
                     @Param("from") Integer from,
                     @Param("to") Integer to);

    /**
     * 查询待确认且创建时间早于给定时刻的超时单（供定时任务关单）。
     *
     * @param before 时间阈值（早于此值的视为超时）
     * @return 超时待确认单列表
     */
    List<ExchangeOrder> selectTimeout(@Param("before") LocalDateTime before);

}

