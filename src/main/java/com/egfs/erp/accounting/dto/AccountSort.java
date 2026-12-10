package com.egfs.erp.accounting.dto;

public enum AccountSort {
    NAME("name"),
    ACCOUNT_NUMBER("accountNumber"),
    ENGLISH_NAME("englishName");

    private final String property;

    AccountSort(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }
}
