package com.csu.loop.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 举报与反馈表实体，对应表 {@code report}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class Report implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 被举报物品id */
    private Integer itemId;

    /** 提交人id */
    private Integer reporterId;

    /** 类型：举报/功能异常/审核异议/账号申诉/改进建议 */
    private String reportType;

    /** 举报或反馈内容 */
    private String reportContent;

    /** 处理状态：0待处理 1已处置 2已关闭 */
    private Integer handleStatus;

    /** 处置人账号 */
    private String handleUser;

    /** 处置时间 */
    private LocalDateTime handleTime;

    /** 提交时间 */
    private LocalDateTime createTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getReporterId() {
        return reporterId;
    }

    public void setReporterId(Integer reporterId) {
        this.reporterId = reporterId;
    }

    public String getReportType() {
        return reportType;
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public String getReportContent() {
        return reportContent;
    }

    public void setReportContent(String reportContent) {
        this.reportContent = reportContent;
    }

    public Integer getHandleStatus() {
        return handleStatus;
    }

    public void setHandleStatus(Integer handleStatus) {
        this.handleStatus = handleStatus;
    }

    public String getHandleUser() {
        return handleUser;
    }

    public void setHandleUser(String handleUser) {
        this.handleUser = handleUser;
    }

    public LocalDateTime getHandleTime() {
        return handleTime;
    }

    public void setHandleTime(LocalDateTime handleTime) {
        this.handleTime = handleTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "Report{" +
                "id=" + id +
                ", itemId=" + itemId +
                ", reporterId=" + reporterId +
                ", reportType=" + reportType +
                ", reportContent=" + reportContent +
                ", handleStatus=" + handleStatus +
                ", handleUser=" + handleUser +
                ", handleTime=" + handleTime +
                ", createTime=" + createTime +
                '}';
    }
}
