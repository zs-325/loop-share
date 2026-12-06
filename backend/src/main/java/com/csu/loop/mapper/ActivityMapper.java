package com.csu.loop.mapper;

import com.csu.loop.entity.Activity;
import java.util.List;

/**
 * 换物集市与主题活动表（{@code activity}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/ActivityMapper.xml。</p>
 */
public interface ActivityMapper {

    /** 按主键查询，查不到返回 null。 */
    Activity selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<Activity> selectPage(Activity condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(Activity entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(Activity entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

}
