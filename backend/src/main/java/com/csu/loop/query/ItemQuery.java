package com.csu.loop.query;

/**
 * 我的发布列表查询条件。
 *
 * <p>配合 PageHelper 使用：分页参数由 Service 用 {@code PageHelper.startPage} 显式传入，
 * 本类只承载业务筛选条件。</p>
 */
public class ItemQuery {

    /** 状态筛选：空表示全部；0待审核 1在售 2锁定 3已完成 4已下架 */
    private Integer status;

    /** 页码，从 1 开始；空按第 1 页处理 */
    private Integer pageNum;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }
}
