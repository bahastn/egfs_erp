package com.egfs.erp.accounting.dto;

import org.springframework.data.domain.Sort;

public record AccountSearchCriteria(
        long groupId,
        String query,
        AccountSearchField field,
        boolean activeOnly,
        int page,
        int size,
        AccountSort sort,
        Sort.Direction direction
) {
}
