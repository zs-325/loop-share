package com.csu.loop.dto;

/**
 * 技能发布 / 编辑入参。
 *
 * <p>带 {@code id} 表示编辑、不带表示新增。{@code status=0} 表示关闭该技能。</p>
 */
public class SkillSaveDTO {

    /** 技能 id：空为新增，非空为编辑（含关闭） */
    private Integer id;

    /** 技能名称 */
    private String skillName;

    /** 技能类型：1我能提供 2我需要 */
    private Integer skillType;

    /** 熟练程度（内置枚举取值：入门/熟练/精通） */
    private String level;

    /** 技能说明 */
    private String description;

    /** 期望交换的技能 */
    private String expectSkill;

    /** 状态：1有效 0已关闭；编辑时携带 0 即关闭 */
    private Integer status;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getSkillName() {
        return skillName;
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public Integer getSkillType() {
        return skillType;
    }

    public void setSkillType(Integer skillType) {
        this.skillType = skillType;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getExpectSkill() {
        return expectSkill;
    }

    public void setExpectSkill(String expectSkill) {
        this.expectSkill = expectSkill;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
