package com.egfs.erp.accounting.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class JournalEntryLineForm {

    private Long id;

    @NotNull(message = "{validation.required}")
    @Min(value = 1, message = "{validation.positive}")
    private Long accountNumber;

    private String accountName;

    @Digits(integer = 15, fraction = 4, message = "{validation.money}")
    private BigDecimal debitAmount;

    @Digits(integer = 15, fraction = 4, message = "{validation.money}")
    private BigDecimal creditAmount;

    private String description;

    private String reference;

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }

    public Long getAccountNumber() { return accountNumber; }
    public void setAccountNumber(Long value) { accountNumber = value; }

    public String getAccountName() { return accountName; }
    public void setAccountName(String value) { accountName = value; }

    public BigDecimal getDebitAmount() { return debitAmount; }
    public void setDebitAmount(BigDecimal value) { debitAmount = value; }

    public BigDecimal getCreditAmount() { return creditAmount; }
    public void setCreditAmount(BigDecimal value) { creditAmount = value; }

    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }

    public String getReference() { return reference; }
    public void setReference(String value) { reference = value; }
}
