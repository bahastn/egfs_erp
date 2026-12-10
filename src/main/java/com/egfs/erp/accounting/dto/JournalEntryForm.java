package com.egfs.erp.accounting.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class JournalEntryForm {

    private Long id;

    @NotNull(message = "{validation.required}")
    @NotBlank(message = "{validation.required}")
    @Size(max = 50, message = "{validation.maxLength}")
    private String journalNumber;

    @NotNull(message = "{validation.required}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate entryDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime entryTime;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate otherDate;

    @Size(max = 20, message = "{validation.maxLength}")
    private String hijriDate;

    private Short currencyCode;

    private BigDecimal exchangeRate;

    @Size(max = 255, message = "{validation.maxLength}")
    private String description;

    @Size(max = 50, message = "{validation.maxLength}")
    private String reference;

    @Size(max = 50, message = "{validation.maxLength}")
    private String referenceNumber;

    @Size(max = 50, message = "{validation.maxLength}")
    private String sanadNumber;

    @NotEmpty(message = "{journal.linesRequired}")
    @Valid
    private List<JournalEntryLineForm> lines = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }

    public String getJournalNumber() { return journalNumber; }
    public void setJournalNumber(String value) { journalNumber = value; }

    public LocalDate getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDate value) { entryDate = value; }

    public LocalTime getEntryTime() { return entryTime; }
    public void setEntryTime(LocalTime value) { entryTime = value; }

    public LocalDate getOtherDate() { return otherDate; }
    public void setOtherDate(LocalDate value) { otherDate = value; }

    public String getHijriDate() { return hijriDate; }
    public void setHijriDate(String value) { hijriDate = value; }

    public Short getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(Short value) { currencyCode = value; }

    public BigDecimal getExchangeRate() { return exchangeRate; }
    public void setExchangeRate(BigDecimal value) { exchangeRate = value; }

    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }

    public String getReference() { return reference; }
    public void setReference(String value) { reference = value; }

    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String value) { referenceNumber = value; }

    public String getSanadNumber() { return sanadNumber; }
    public void setSanadNumber(String value) { sanadNumber = value; }

    public List<JournalEntryLineForm> getLines() { return lines; }
    public void setLines(List<JournalEntryLineForm> value) { lines = value; }
}
