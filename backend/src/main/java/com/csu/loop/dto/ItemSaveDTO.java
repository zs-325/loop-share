package com.csu.loop.dto;

import java.math.BigDecimal;

/**
 * 物品发布/编辑入参。
 *
 * <p>以 {@code multipart/form-data} 表单提交，字段与发布页一一对应；
 * 图片由 Controller 单独以 {@code images} 多文件参数接收，不放在本 DTO。</p>
 *
 * <p>带 {@code id} 表示编辑、不带表示新增。</p>
 */
public class ItemSaveDTO {

    /** 物品 id：空为新增，非空为编辑 */
    private Integer id;

    /** 物品标题 */
    private String title;

    /** 分类 id */
    private Integer categoryId;

    /** 成色（内置枚举取值） */
    private String conditionLevel;

    /** 流转模式：exchange/consign/rent/borrow */
    private String tradeMode;

    /** 期望交换的物品，交换模式使用 */
    private String expectItem;

    /** 寄售价格，寄售模式使用 */
    private BigDecimal price;

    /** 日租金，租赁模式使用 */
    private BigDecimal dailyRent;

    /** 最长可租天数，租赁模式使用 */
    private Integer maxRentDays;

    /** 所在校区 */
    private String campus;

    /** 建议面交地点（内置枚举取值） */
    private String tradePlace;

    /** 物品描述 */
    private String description;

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
}
