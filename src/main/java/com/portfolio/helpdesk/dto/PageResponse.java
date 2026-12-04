package com.portfolio.helpdesk.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Stable JSON for paginated lists. Returning Spring's Page directly is discouraged because its
 * JSON shape is an internal detail that may change between versions.
 *
 * @param page zero-based page number
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
