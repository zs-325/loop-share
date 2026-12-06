package com.csu.loop.dto;

/**
 * 物品上下架入参。
 *
 * <p>只允许两种目标状态：1 上架、4 下架。具体由 Service 校验并走状态机 transit。</p>
 */
public class ItemStatusDTO {

    /** 物品 id */
    private Integer id;

    /** 目标状态：1 上架 / 4 下架 */
    private Integer targetStatus;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getTargetStatus() {
        return targetStatus;
    }

    public void setTargetStatus(Integer targetStatus) {
        this.targetStatus = targetStatus;
    }
}
