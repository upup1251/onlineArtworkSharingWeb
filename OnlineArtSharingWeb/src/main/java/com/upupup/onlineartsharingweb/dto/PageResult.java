package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class PageResult<T> {
    private long page;
    private long pageSize;
    private long total;
    private long totalPages;
    private List<T> records;

    public static <T> PageResult<T> of(List<T> source, long page, long pageSize) {
        List<T> safeSource = source == null ? Collections.emptyList() : source;
        long normalizedPageSize = pageSize <= 0 ? 10 : pageSize;
        long normalizedPage = page <= 0 ? 1 : page;
        long total = safeSource.size();
        long fromIndex = Math.min((normalizedPage - 1) * normalizedPageSize, total);
        long toIndex = Math.min(fromIndex + normalizedPageSize, total);

        PageResult<T> result = new PageResult<>();
        result.setPage(normalizedPage);
        result.setPageSize(normalizedPageSize);
        result.setTotal(total);
        result.setTotalPages(total == 0 ? 0 : (total + normalizedPageSize - 1) / normalizedPageSize);
        result.setRecords(safeSource.subList((int) fromIndex, (int) toIndex));
        return result;
    }
}
