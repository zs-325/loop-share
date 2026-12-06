package com.csu.loop.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 运营统计日表实体，对应表 {@code stat_daily}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class StatDaily implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 统计日期 */
    private LocalDate statDate;

    /** 校区，ALL表示汇总 */
    private String campus;

    /** 当日发布量 */
    private Integer publishCount;

    /** 当日流转单数 */
    private Integer orderCount;

    /** 当日完成数 */
    private Integer finishCount;

    /** 当日捐赠数 */
    private Integer donationCount;

    /** 当日违约数 */
    private Integer noShowCount;

    /** 当日活跃用户数 */
    private Integer activeUserCount;

    /** 生成时间 */
    private LocalDateTime createTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LocalDate getStatDate() {
        return statDate;
    }

    public void setStatDate(LocalDate statDate) {
        this.statDate = statDate;
    }

    public String getCampus() {
        return campus;
    }

    public void setCampus(String campus) {
        this.campus = campus;
    }

    public Integer getPublishCount() {
        return publishCount;
    }

    public void setPublishCount(Integer publishCount) {
        this.publishCount = publishCount;
    }

    public Integer getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(Integer orderCount) {
        this.orderCount = orderCount;
    }

    public Integer getFinishCount() {
        return finishCount;
    }

    public void setFinishCount(Integer finishCount) {
        this.finishCount = finishCount;
    }

    public Integer getDonationCount() {
        return donationCount;
    }

    public void setDonationCount(Integer donationCount) {
        this.donationCount = donationCount;
    }

    public Integer getNoShowCount() {
        return noShowCount;
    }

    public void setNoShowCount(Integer noShowCount) {
        this.noShowCount = noShowCount;
    }

    public Integer getActiveUserCount() {
        return activeUserCount;
    }

    public void setActiveUserCount(Integer activeUserCount) {
        this.activeUserCount = activeUserCount;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "StatDaily{" +
                "id=" + id +
                ", statDate=" + statDate +
                ", campus=" + campus +
                ", publishCount=" + publishCount +
                ", orderCount=" + orderCount +
                ", finishCount=" + finishCount +
                ", donationCount=" + donationCount +
                ", noShowCount=" + noShowCount +
                ", activeUserCount=" + activeUserCount +
                ", createTime=" + createTime +
                '}';
    }
}
