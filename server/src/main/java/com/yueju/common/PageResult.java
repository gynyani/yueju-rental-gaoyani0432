/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 分页响应结构
 */
package com.yueju.common;

import java.util.List;

public class PageResult<T> {

    private long total;
    private long pageNum;
    private long pageSize;
    private long pages;
    private List<T> list;

    public PageResult(long total, long pageNum, long pageSize, List<T> list) {
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.pages = pageSize <= 0 ? 0 : (total + pageSize - 1) / pageSize;
        this.list = list;
    }

    public long getTotal() {
        return total;
    }

    public long getPageNum() {
        return pageNum;
    }

    public long getPageSize() {
        return pageSize;
    }

    public long getPages() {
        return pages;
    }

    public List<T> getList() {
        return list;
    }
}
