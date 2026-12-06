package com.csu.loop.vo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 物品列表出参。
 *
 * <p>只暴露展示所需字段，<b>不外泄</b> ownerId、isDeleted 等内部字段。</p>
 */
public class ItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 物品 id */
    private Integer id;
    /** 标题 */
    private String title;
    /** 封面图路径 */
    private String coverUrl;
    /** 分类 id */
    private Integer categoryId;
    /** 成色 */
    private String conditionLevel;
    /** 流转模式 */
    private String tradeMode;
    /** 寄售价格 */
    private BigDecimal price;
    /** 日租金 */
    private BigDecimal dailyRent;
    /** 最长可租天数 */
    private Integer maxRentDays;
    /** 所在校区 */
    private String campus;
    /** 建议面交地点 */
    private String tradePlace;
    /** 状态：0待审核 1在售 2锁定 3已完成 4已下架 */
    private Integer status;
    /** 浏览次数 */
    private Integer viewCount;
    /** 发布时间 */
    private LocalDateTime createTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getConditionLevel() {
        return conditionLevel;
    }

    public void setConditionLevel(String conditionLevel) {
        this.conditionLevel = conditionLevel;
    }

    public String getTradeMode() {
        return tradeMode;
    }

    public void setTradeMode(String tradeMode) {
        this.tradeMode = tradeMode;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getDailyRent() {
        return dailyRent;
    }

    public void setDailyRent(BigDecimal dailyRent) {
        this.dailyRent = dailyRent;
    }

    public Integer getMaxRentDays() {
        return maxRentDays;
    }

    public void setMaxRentDays(Integer maxRentDays) {
        this.maxRentDays = maxRentDays;
    }

    public String getCampus() {
        return campus;
    }

    public void setCampus(String campus) {
        this.campus = campus;
    }

    public String getTradePlace() {
        return tradePlace;
    }

    public void setTradePlace(String tradePlace) {
        this.tradePlace = tradePlace;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
