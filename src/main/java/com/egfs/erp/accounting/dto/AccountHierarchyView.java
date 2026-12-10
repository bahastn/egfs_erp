package com.egfs.erp.accounting.dto;

import java.util.List;

public record AccountHierarchyView(
        List<AccountHierarchyNode> roots,
        List<AccountHierarchyNode> orphans,
        List<AccountHierarchyNode> cycles,
        int totalAccounts
) {
    public AccountHierarchyView {
        roots = List.copyOf(roots);
        orphans = List.copyOf(orphans);
        cycles = List.copyOf(cycles);
    }

    public static AccountHierarchyView empty() {
        return new AccountHierarchyView(List.of(), List.of(), List.of(), 0);
    }
}
