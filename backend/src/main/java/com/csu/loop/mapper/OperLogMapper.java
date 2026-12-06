package com.csu.loop.mapper;

import com.csu.loop.entity.OperLog;
import java.util.List;

/**
 * 操作审计日志（{@code oper_log}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/OperLogMapper.xml。</p>
 */
public interface OperLogMapper {

    /** 按主键查询，查不到返回 null。 */
    OperLog selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<OperLog> selectPage(OperLog condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(OperLog entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(OperLog entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

}
