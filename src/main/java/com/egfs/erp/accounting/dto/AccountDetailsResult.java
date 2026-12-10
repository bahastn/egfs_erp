package com.egfs.erp.accounting.dto;

import java.util.List;

public record AccountDetailsResult(
        AccountDetailsView account,
        AccountSummary parent,
        List<AccountSummary> children
) {
    public AccountDetailsResult {
        children = List.copyOf(children);
    }
}
