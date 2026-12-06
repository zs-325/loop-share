package com.csu.loop.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 履约评价表实体，对应表 {@code review}。
 *
 * <p>本类只做数据搬运，不写业务方法；属性驼峰、列名下划线，
 * 由 Mapper XML 的 resultMap 显式映射。</p>
 */
public class Review implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键自增 */
    private Integer id;

    /** 流转单id */
    private Integer orderId;

    /** 评价人id */
    private Integer fromUserId;

    /** 被评价人id */
    private Integer toUserId;

    /** 评分：1-5 */
    private Integer score;

    /** 评价内容 */
    private String content;

    /** 评价标签，逗号分隔 */
    private String tags;

    /** 评价时间 */
    private LocalDateTime createTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getFromUserId() {
        return fromUserId;
    }

    public void setFromUserId(Integer fromUserId) {
        this.fromUserId = fromUserId;
    }

    public Integer getToUserId() {
        return toUserId;
    }

    public void setToUserId(Integer toUserId) {
        this.toUserId = toUserId;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "Review{" +
                "id=" + id +
                ", orderId=" + orderId +
                ", fromUserId=" + fromUserId +
                ", toUserId=" + toUserId +
                ", score=" + score +
                ", content=" + content +
                ", tags=" + tags +
                ", createTime=" + createTime +
                '}';
    }
}
