package com.csu.loop.query;

/**
 * 技能列表查询条件。
 *
 * <p>配合 PageHelper 使用：分页参数由 Service 用 {@code PageHelper.startPage} 显式传入，
 * 本类只承载业务筛选条件。</p>
 */
public class SkillQuery {

    /** 技能名称（模糊匹配），可空 */
    private String skillName;

    /** 技能类型筛选：1我能提供 2我需要，可空 */
    private Integer skillType;

    /** 熟练度筛选（内置枚举取值），可空 */
    private String level;

    /**
     * 查询范围：{@code mine} 表示只看本人发布的技能（含已关闭）；
     * 其它/为空表示看公开列表（仅有效技能）。
     */
    private String scope;

    /** 页码，从 1 开始；空按第 1 页处理 */
    private Integer pageNum;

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

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }
}
