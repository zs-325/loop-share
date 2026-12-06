package com.csu.loop.mapper;

import com.csu.loop.entity.Skill;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 技能交换表（{@code skill}）的数据访问接口。
 *
 * <p>只做单表 CRUD，不写业务判断；SQL 见 resources/mapper/SkillMapper.xml。</p>
 */
public interface SkillMapper {

    /** 按主键查询，查不到返回 null。 */
    Skill selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<Skill> selectPage(Skill condition);

    /** 按主键删除。 */
    int deleteById(Integer id);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(Skill entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(Skill entity);

    /**
     * 某用户某类型下的有效技能数（{@code status=1}），用于「同类技能最多 3 条」上限判定；
     * 已关闭的技能不计入名额。
     *
     * @param userId    发布人 id
     * @param skillType 技能类型：1我能提供 2我需要
     * @return 有效技能计数
     */
    int countByUserAndType(@Param("userId") Integer userId,
                           @Param("skillType") Integer skillType);

}

