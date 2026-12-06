package com.csu.loop.mapper;

import com.csu.loop.entity.Category;
import java.util.List;

/**
 * 物品分类表（{@code category}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/CategoryMapper.xml。</p>
 */
public interface CategoryMapper {

    /** 按主键查询，查不到返回 null。 */
    Category selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<Category> selectPage(Category condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(Category entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(Category entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

}
