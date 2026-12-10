package com.egfs.erp.accounting.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "journal_entry")
public class JournalEntry {

    public enum Status {
        PENDING, POSTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private Long groupId;

    @Column(name = "journal_number", nullable = false)
    private Long journalNumber;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Column(name = "entry_time")
    private LocalTime entryTime;

    @Column(name = "other_date")
    private LocalDate otherDate;

    @Column(name = "hijri_date", length = 20)
    private String hijriDate;

    @Column(name = "currency_code")
    private Short currencyCode;

    @Column(name = "exchange_rate", precision = 19, scale = 6)
    private BigDecimal exchangeRate = BigDecimal.ONE;

    @Column(length = 255)
    private String description;

    @Column(length = 50)
    private String reference;

    @Column(name = "reference_number", length = 50)
    private String referenceNumber;

    @Column(name = "sanad_number", length = 50)
    private String sanadNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;

    @Column(name = "created_by", length = 80)
    private String createdBy;

    @OneToMany(mappedBy = "journalEntry", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber")
    private List<JournalEntryLine> lines = new ArrayList<>();

    protected JournalEntry() {
    }

    public JournalEntry(Long groupId, Long journalNumber, LocalDate entryDate, String createdBy) {
        this.groupId = groupId;
        this.journalNumber = journalNumber;
        this.entryDate = entryDate;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public Long getGroupId() { return groupId; }
    public Long getJournalNumber() { return journalNumber; }
    public void setJournalNumber(Long value) { journalNumber = value; }
    public LocalDate getEntryDate() { return entryDate; }
    public LocalTime getEntryTime() { return entryTime; }
    public LocalDate getOtherDate() { return otherDate; }
    public String getHijriDate() { return hijriDate; }
    public Short getCurrencyCode() { return currencyCode; }
    public BigDecimal getExchangeRate() { return exchangeRate; }
    public String getDescription() { return description; }
    public String getReference() { return reference; }
    public String getReferenceNumber() { return referenceNumber; }
    public String getSanadNumber() { return sanadNumber; }
    public Status getStatus() { return status; }
    public String getCreatedBy() { return createdBy; }
    public List<JournalEntryLine> getLines() { return lines; }

    public void setEntryTime(LocalTime value) { entryTime = value; }
    public void setOtherDate(LocalDate value) { otherDate = value; }
    public void setHijriDate(String value) { hijriDate = value; }
    public void setCurrencyCode(Short value) { currencyCode = value; }
    public void setExchangeRate(BigDecimal value) { exchangeRate = value; }
    public void setDescription(String value) { description = value; }
    public void setReference(String value) { reference = value; }
    public void setReferenceNumber(String value) { referenceNumber = value; }
    public void setSanadNumber(String value) { sanadNumber = value; }
    public void setStatus(Status value) { status = value; }

    public void replaceLines(List<JournalEntryLine> newLines) {
        lines.clear();
        lines.addAll(newLines);
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).setLineNumber((short) (i + 1));
            lines.get(i).setJournalEntry(this);
        }
    }

    public BigDecimal totalDebits() {
        return lines.stream()
                .map(JournalEntryLine::getDebitAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalCredits() {
        return lines.stream()
                .map(JournalEntryLine::getCreditAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
