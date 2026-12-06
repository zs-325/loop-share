package com.csu.loop.mapper;

import com.csu.loop.entity.CreditLog;
import java.util.List;

/**
 * 诚信积分流水表（{@code credit_log}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/CreditLogMapper.xml。</p>
 */
public interface CreditLogMapper {

    /** 按主键查询，查不到返回 null。 */
    CreditLog selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<CreditLog> selectPage(CreditLog condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(CreditLog entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(CreditLog entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

}
