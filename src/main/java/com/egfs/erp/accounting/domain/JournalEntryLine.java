package com.egfs.erp.accounting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "journal_entry_line")
public class JournalEntryLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "journal_entry_id", nullable = false)
    private JournalEntry journalEntry;

    @Column(name = "line_number", nullable = false)
    private Short lineNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "debit_amount", precision = 19, scale = 4, nullable = false)
    private BigDecimal debitAmount = BigDecimal.ZERO;

    @Column(name = "credit_amount", precision = 19, scale = 4, nullable = false)
    private BigDecimal creditAmount = BigDecimal.ZERO;

    @Column(length = 255)
    private String description;

    @Column(length = 50)
    private String reference;

    @Column(name = "other_date")
    private LocalDate otherDate;

    protected JournalEntryLine() {
    }

    public JournalEntryLine(Account account, BigDecimal debitAmount, BigDecimal creditAmount) {
        this.account = account;
        this.debitAmount = debitAmount == null ? BigDecimal.ZERO : debitAmount;
        this.creditAmount = creditAmount == null ? BigDecimal.ZERO : creditAmount;
    }

    public Long getId() { return id; }
    public JournalEntry getJournalEntry() { return journalEntry; }
    public Short getLineNumber() { return lineNumber; }
    public Account getAccount() { return account; }
    public BigDecimal getDebitAmount() { return debitAmount; }
    public BigDecimal getCreditAmount() { return creditAmount; }
    public String getDescription() { return description; }
    public String getReference() { return reference; }
    public LocalDate getOtherDate() { return otherDate; }

    public void setJournalEntry(JournalEntry value) { journalEntry = value; }
    public void setLineNumber(Short value) { lineNumber = value; }
    public void setAccount(Account value) { account = value; }
    public void setDebitAmount(BigDecimal value) { debitAmount = value == null ? BigDecimal.ZERO : value; }
    public void setCreditAmount(BigDecimal value) { creditAmount = value == null ? BigDecimal.ZERO : value; }
    public void setDescription(String value) { description = value; }
    public void setReference(String value) { reference = value; }
    public void setOtherDate(LocalDate value) { otherDate = value; }
}
