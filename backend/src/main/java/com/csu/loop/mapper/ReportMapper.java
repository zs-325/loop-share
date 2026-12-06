package com.csu.loop.mapper;

import com.csu.loop.entity.Report;
import java.util.List;

/**
 * 举报与反馈表（{@code report}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/ReportMapper.xml。</p>
 */
public interface ReportMapper {

    /** 按主键查询，查不到返回 null。 */
    Report selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<Report> selectPage(Report condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(Report entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(Report entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

}
