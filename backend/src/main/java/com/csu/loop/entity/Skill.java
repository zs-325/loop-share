package com.csu.loop.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 技能交换表实体，对应表 {@code skill}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class Skill implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 发布人id */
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

    @Override
    public String toString() {
        return "Skill{" +
                "id=" + id +
                ", userId=" + userId +
                ", skillName=" + skillName +
                ", skillType=" + skillType +
                ", level=" + level +
                ", description=" + description +
                ", expectSkill=" + expectSkill +
                ", status=" + status +
                ", createTime=" + createTime +
                '}';
    }
}
