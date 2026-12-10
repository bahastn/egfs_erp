package com.egfs.erp.accounting.dto;

import java.math.BigDecimal;
import java.util.List;

public record AccountHierarchyNode(
        Long accountNumber,
        String name,
        String englishName,
        Short accountType,
        Short currency,
        Boolean active,
        Boolean detailAccount,
        Short declaredChildCount,
        Short viewLevel,
        BigDecimal balance,
        BigDecimal accountCurrencyBalance,
        List<AccountHierarchyNode> children
) {
    public AccountHierarchyNode {
        children = List.copyOf(children);
    }
}
