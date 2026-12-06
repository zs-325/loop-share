package com.csu.loop.common;

import com.github.pagehelper.PageInfo;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 分页结果封装。
 *
 * <p>Service 层用 PageHelper 分页后，从 {@link PageInfo} 转换成这个类再返回，
 * <b>不把 PageInfo 直接透传给前端</b>（PageInfo 字段多、结构随版本变化，属于框架内部对象）。</p>
 *
 * <p>前端拿到的是固定的三字段：{@code {total, list, pages}}。</p>
 *
 * @param <T> 列表元素类型
 */
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 总记录数 */
    private Long total;

    /** 当前页数据 */
    private List<T> list;

    /** 总页数 */
    private Integer pages;

    public PageResult() {
    }

    public PageResult(Long total, List<T> list, Integer pages) {
        this.total = total;
        this.list = list;
        this.pages = pages;
    }

    /**
     * 由 PageHelper 的 PageInfo 转换而来，Service 层统一用这个入口。
     *
     * @param pageInfo PageHelper 分页查询后得到的对象
     * @return 只含 total / list / pages 的分页结果
     */
    public static <T> PageResult<T> of(PageInfo<T> pageInfo) {
        return new PageResult<>(pageInfo.getTotal(), pageInfo.getList(), pageInfo.getPages());
    }

    /** 空结果，查询无数据时用，避免前端拿到 null。 */
    public static <T> PageResult<T> empty() {
        return new PageResult<>(0L, Collections.emptyList(), 0);
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    @Override
    public String toString() {
        return "PageResult{total=" + total + ", pages=" + pages + ", listSize="
                + (list == null ? 0 : list.size()) + '}';
    }
}
