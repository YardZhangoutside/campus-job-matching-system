package com.smh.jobmatching.common;

import java.util.Collections;
import java.util.List;

/**
 * 分页查询响应结构。
 *
 * @param <T> 分页记录的数据类型
 */
public class PageResult<T> {

    private final long current;
    private final long size;
    private final long total;
    private final long pages;
    private final List<T> records;

    private PageResult(long current, long size, long total, long pages, List<T> records) {
        this.current = current;
        this.size = size;
        this.total = total;
        this.pages = pages;
        this.records = records == null ? Collections.emptyList() : records;
    }

    public static <T> PageResult<T> of(
            long current,
            long size,
            long total,
            long pages,
            List<T> records
    ) {
        return new PageResult<>(current, size, total, pages, records);
    }

    public long getCurrent() {
        return current;
    }

    public long getSize() {
        return size;
    }

    public long getTotal() {
        return total;
    }

    public long getPages() {
        return pages;
    }

    public List<T> getRecords() {
        return records;
    }
}
