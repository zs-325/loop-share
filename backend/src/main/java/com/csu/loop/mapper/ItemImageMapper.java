package com.csu.loop.mapper;

import com.csu.loop.entity.ItemImage;
import java.util.List;

/**
 * 物品图片表（{@code item_image}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/ItemImageMapper.xml。</p>
 */
public interface ItemImageMapper {

    /** 按主键查询，查不到返回 null。 */
    ItemImage selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<ItemImage> selectPage(ItemImage condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(ItemImage entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(ItemImage entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

    /** 按物品 id 删除该物品的全部图片（编辑时先清后插）。 */
    int deleteByItemId(Integer itemId);

}
