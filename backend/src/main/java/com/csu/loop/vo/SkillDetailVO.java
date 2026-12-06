package com.csu.loop.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 技能详情出参：目标技能 + 互补推荐列表。
 *
 * <p>{@link #recommends} 为「互补推荐」候选：对方「我能提供」命中我「我需要」（或反之）
 * 的项标记 {@code highComplement=true} 并置顶，其余非互补项按时间倒序排在后面。</p>
 */
public class SkillDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标技能详情 */
    private SkillVO skill;

    /** 互补推荐列表（互补项置顶） */
    private List<SkillVO> recommends;

    public SkillVO getSkill() {
        return skill;
    }

    public void setSkill(SkillVO skill) {
        this.skill = skill;
    }

    public List<SkillVO> getRecommends() {
        return recommends;
    }

    public void setRecommends(List<SkillVO> recommends) {
        this.recommends = recommends;
    }
}
