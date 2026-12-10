package com.egfs.erp.accounting.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountDetailsView(
        Long groupId,
        Long accountNumber,
        String cleanName,
        String englishCleanName,
        String name,
        String englishName,
        String address1,
        String address2,
        String homePhone,
        String workPhone,
        String faxPhone,
        String solarPhone,
        Long workVatNumber,
        Short branch,
        Short accountType,
        Short currency,
        Boolean active,
        Long fatherNumber,
        Short childCount,
        Short viewLevel,
        Boolean detailAccount,
        BigDecimal initialBalance,
        BigDecimal debitSum,
        BigDecimal creditSum,
        BigDecimal balance,
        BigDecimal accountCurrencyInitialBalance,
        BigDecimal accountCurrencyDebitSum,
        BigDecimal accountCurrencyCreditSum,
        BigDecimal accountCurrencyBalance,
        BigDecimal estimatedBalance,
        BigDecimal accountCurrencyEstimatedBalance,
        String remark,
        LocalDateTime lastAccountingTransactionAt,
        LocalDateTime lastStockTransactionAt
) {
}
