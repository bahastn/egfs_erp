package com.egfs.erp.accounting.service;

import java.math.BigDecimal;

public final class AccountBalanceCalculator {

    private AccountBalanceCalculator() {
    }

    public static BigDecimal calculate(BigDecimal initialBalance, BigDecimal debitSum, BigDecimal creditSum) {
        if (initialBalance == null || debitSum == null || creditSum == null) {
            return null;
        }
        return initialBalance.add(debitSum).subtract(creditSum);
    }
}
