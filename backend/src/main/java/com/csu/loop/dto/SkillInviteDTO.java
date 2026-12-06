package com.csu.loop.dto;

/**
 * 技能互换邀约入参：对某条技能发起互换邀约。
 */
public class SkillInviteDTO {

    /** 被邀约的技能 id（对方发布的技能，不能是本人发布） */
    private Integer skillId;

    public Integer getSkillId() {
        return skillId;
    }

    public void setSkillId(Integer skillId) {
        this.skillId = skillId;
    }
}
