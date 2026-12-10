package com.egfs.erp.accounting.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountView(
        Long id,
        Long accountNumber,
        String name,
        String englishName,
        Short accountType,
        Short currency,
        Boolean active,
        BigDecimal balance,
        BigDecimal accountCurrencyBalance,
        BigDecimal estimatedBalance,
        LocalDateTime lastAccountingTransactionAt,
        LocalDateTime lastStockTransactionAt,
        String remark
) {
}
