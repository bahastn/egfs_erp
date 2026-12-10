package com.egfs.erp.accounting.dto;

public record AccountSummary(
        Long accountNumber,
        String name,
        String englishName,
        Boolean active
) {
}
