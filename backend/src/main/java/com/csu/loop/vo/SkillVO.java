package com.csu.loop.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 技能出参。
 *
 * <p>{@code highComplement} 仅在「互补推荐」（技能详情）场景下有意义：
 * 命中「对方提供↔我需要」或「对方需要↔我能提供」时为 true，用于前端置顶与标记。</p>
 */
public class SkillVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 技能 id */
    private Integer id;
    /** 发布人 id */
    private Integer userId;
    /** 技能名称 */
    private String skillName;
    /** 技能类型：1我能提供 2我需要 */
    private Integer skillType;
    /** 熟练程度 */
    private String level;
    /** 技能说明 */
    private String description;
    /** 期望交换的技能 */
    private String expectSkill;
    /** 状态：1有效 0已关闭 */
    private Integer status;
    /** 发布时间 */
    private LocalDateTime createTime;
    /** 是否高度互补（仅互补推荐场景使用） */
    private Boolean highComplement;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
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

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public Boolean getHighComplement() {
        return highComplement;
    }

    public void setHighComplement(Boolean highComplement) {
        this.highComplement = highComplement;
    }
}
