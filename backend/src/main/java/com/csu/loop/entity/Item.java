package com.csu.loop.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 闲置物品表实体，对应表 {@code item}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class Item implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 发布人id */
    private Integer ownerId;

    /** 物品标题 */
    private String title;

    /** 分类id */
    private Integer categoryId;

    /** 成色 */
    private String conditionLevel;

    /** 流转模式：exchange/consign/rent/borrow */
    private String tradeMode;

    /** 期望交换的物品 */
    private String expectItem;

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

    /** 物品描述 */
    private String description;

    /** 封面图路径 */
    private String coverUrl;

    /** 状态：0待审核 1在售 2锁定 3已完成 4已下架 */
    private Integer status;

    /** 浏览次数 */
    private Integer viewCount;

    /** 逻辑删除：0正常 1已删除 */
    private Integer isDeleted;

    /** 发布时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Integer ownerId) {
        this.ownerId = ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public String getExpectItem() {
        return expectItem;
    }

    public void setExpectItem(String expectItem) {
        this.expectItem = expectItem;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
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

    public Integer getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return "Item{" +
                "id=" + id +
                ", ownerId=" + ownerId +
                ", title=" + title +
                ", categoryId=" + categoryId +
                ", conditionLevel=" + conditionLevel +
                ", tradeMode=" + tradeMode +
                ", expectItem=" + expectItem +
                ", price=" + price +
                ", dailyRent=" + dailyRent +
                ", maxRentDays=" + maxRentDays +
                ", campus=" + campus +
                ", tradePlace=" + tradePlace +
                ", description=" + description +
                ", coverUrl=" + coverUrl +
                ", status=" + status +
                ", viewCount=" + viewCount +
                ", isDeleted=" + isDeleted +
                ", createTime=" + createTime +
                ", updateTime=" + updateTime +
                '}';
    }
}
