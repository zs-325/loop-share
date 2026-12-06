package com.csu.loop.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物品图片表实体，对应表 {@code item_image}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class ItemImage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 物品id */
    private Integer itemId;

    /** 图片路径 */
    private String imgUrl;

    /** 排序号，0为封面 */
    private Integer sortNo;

    /** 上传时间 */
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

    public String getImgUrl() {
        return imgUrl;
    }

    public void setImgUrl(String imgUrl) {
        this.imgUrl = imgUrl;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "ItemImage{" +
                "id=" + id +
                ", itemId=" + itemId +
                ", imgUrl=" + imgUrl +
                ", sortNo=" + sortNo +
                ", createTime=" + createTime +
                '}';
    }
}
