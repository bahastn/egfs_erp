package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.domain.JournalEntry;
import com.egfs.erp.accounting.domain.JournalEntryLine;
import com.egfs.erp.accounting.dto.JournalEntryForm;
import com.egfs.erp.accounting.dto.JournalEntryLineForm;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.accounting.repository.JournalEntryLineRepository;
import com.egfs.erp.accounting.repository.JournalEntryRepository;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.security.service.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class JournalEntryService {

    private final JournalEntryRepository journalEntryRepository;
    private final JournalEntryLineRepository journalEntryLineRepository;
    private final AccountRepository accountRepository;
    private final BusinessGroupRepository groupRepository;
    private final AuditService auditService;

    public JournalEntryService(JournalEntryRepository journalEntryRepository,
                               JournalEntryLineRepository journalEntryLineRepository,
                               AccountRepository accountRepository,
                               BusinessGroupRepository groupRepository,
                               AuditService auditService) {
        this.journalEntryRepository = journalEntryRepository;
        this.journalEntryLineRepository = journalEntryLineRepository;
        this.accountRepository = accountRepository;
        this.groupRepository = groupRepository;
        this.auditService = auditService;
    }

    @PreAuthorize("hasAuthority('ACCOUNT_READ')")
    @Transactional(readOnly = true)
    public List<JournalEntry> list(long groupId) {
        requireGroup(groupId);
        return journalEntryRepository.findAllByGroupIdWithLines(groupId);
    }

    @PreAuthorize("hasAuthority('ACCOUNT_READ')")
    @Transactional(readOnly = true)
    public Optional<JournalEntry> find(long groupId, long journalNumber) {
        requireGroup(groupId);
        return journalEntryRepository.findByGroupIdAndJournalNumberWithLines(groupId, journalNumber);
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional(readOnly = true)
    public JournalEntryForm formFor(long groupId, long journalNumber) {
        JournalEntry entry = requiredEntry(groupId, journalNumber);
        JournalEntryForm form = new JournalEntryForm();
        form.setId(entry.getId());
        form.setJournalNumber(String.valueOf(entry.getJournalNumber()));
        form.setEntryDate(entry.getEntryDate());
        form.setEntryTime(entry.getEntryTime());
        form.setOtherDate(entry.getOtherDate());
        form.setHijriDate(entry.getHijriDate());
        form.setCurrencyCode(entry.getCurrencyCode());
        form.setExchangeRate(entry.getExchangeRate());
        form.setDescription(entry.getDescription());
        form.setReference(entry.getReference());
        form.setReferenceNumber(entry.getReferenceNumber());
        form.setSanadNumber(entry.getSanadNumber());
        form.setLines(entry.getLines().stream().map(this::toLineForm).toList());
        return form;
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional
    public long create(long groupId, JournalEntryForm form, String createdBy) {
        requireGroup(groupId);
        Long journalNumber = parseJournalNumber(form.getJournalNumber());
        validate(groupId, form, null);
        JournalEntry entry = new JournalEntry(groupId, journalNumber, form.getEntryDate(), createdBy);
        applyHeader(entry, form);
        entry.replaceLines(buildLines(groupId, form));
        journalEntryRepository.saveAndFlush(entry);
        auditService.recordBusinessEvent("JOURNAL_CREATED", summary(entry));
        return entry.getJournalNumber();
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional
    public void update(long groupId, long journalNumber, JournalEntryForm form) {
        JournalEntry entry = requiredEntry(groupId, journalNumber);
        if (entry.getStatus() != JournalEntry.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending journals can be edited");
        }
        Long newJournalNumber = parseJournalNumber(form.getJournalNumber());
        validate(groupId, form, journalNumber);
        applyHeader(entry, form);
        entry.setJournalNumber(newJournalNumber);
        entry.replaceLines(buildLines(groupId, form));
        journalEntryRepository.saveAndFlush(entry);
        auditService.recordBusinessEvent("JOURNAL_UPDATED", summary(entry));
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional
    public void delete(long groupId, long journalNumber) {
        JournalEntry entry = requiredEntry(groupId, journalNumber);
        if (entry.getStatus() != JournalEntry.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending journals can be deleted");
        }
        journalEntryRepository.delete(entry);
        journalEntryRepository.flush();
        auditService.recordBusinessEvent("JOURNAL_DELETED", summary(entry));
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional
    public void post(long groupId, long journalNumber) {
        JournalEntry entry = requiredEntry(groupId, journalNumber);
        if (entry.getStatus() != JournalEntry.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Journal is already posted");
        }
        entry.setStatus(JournalEntry.Status.POSTED);
        journalEntryRepository.saveAndFlush(entry);
        auditService.recordBusinessEvent("JOURNAL_POSTED", summary(entry));
    }

    private void validate(long groupId, JournalEntryForm form, Long existingJournalNumber) {
        Long journalNumber = parseJournalNumber(form.getJournalNumber());
        if (!journalNumber.equals(existingJournalNumber)
                && journalEntryRepository.existsByGroupIdAndJournalNumber(groupId, journalNumber)) {
            throw new JournalValidationException("journalNumber", "journal.error.duplicate");
        }
        if (form.getLines() == null || form.getLines().isEmpty()) {
            throw new JournalValidationException(null, "journal.linesRequired");
        }
        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;
        for (int index = 0; index < form.getLines().size(); index++) {
            JournalEntryLineForm line = form.getLines().get(index);
            String accountField = "lines[" + index + "].accountNumber";
            String amountField = "lines[" + index + "].debitAmount";
            if (line.getAccountNumber() == null) {
                throw new JournalValidationException(accountField, "journal.error.accountRequired");
            }
            Account account = accountRepository.findByGroupIdAndAccountNumber(groupId, line.getAccountNumber())
                    .orElseThrow(() -> new JournalValidationException(accountField, "journal.error.accountMissing"));
            if (!Boolean.TRUE.equals(account.getDetailAccount())) {
                throw new JournalValidationException(accountField, "journal.error.accountNotDetail");
            }
            BigDecimal debit = line.getDebitAmount() == null ? BigDecimal.ZERO : line.getDebitAmount();
            BigDecimal credit = line.getCreditAmount() == null ? BigDecimal.ZERO : line.getCreditAmount();
            if (debit.compareTo(BigDecimal.ZERO) < 0 || credit.compareTo(BigDecimal.ZERO) < 0) {
                throw new JournalValidationException(amountField, "journal.error.negativeAmount");
            }
            if (debit.compareTo(BigDecimal.ZERO) != 0 && credit.compareTo(BigDecimal.ZERO) != 0) {
                throw new JournalValidationException(amountField, "journal.error.bothSides");
            }
            if (debit.compareTo(BigDecimal.ZERO) == 0 && credit.compareTo(BigDecimal.ZERO) == 0) {
                throw new JournalValidationException(amountField, "journal.error.noAmount");
            }
            totalDebits = totalDebits.add(debit);
            totalCredits = totalCredits.add(credit);
        }
        if (totalDebits.compareTo(totalCredits) != 0) {
            throw new JournalValidationException(null, "journal.error.unbalanced");
        }
    }

    private List<JournalEntryLine> buildLines(long groupId, JournalEntryForm form) {
        List<JournalEntryLine> lines = new ArrayList<>();
        for (JournalEntryLineForm lineForm : form.getLines()) {
            Account account = accountRepository.findByGroupIdAndAccountNumber(groupId, lineForm.getAccountNumber())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Account disappeared during validation"));
            JournalEntryLine line = new JournalEntryLine(account,
                    lineForm.getDebitAmount() == null ? BigDecimal.ZERO : lineForm.getDebitAmount(),
                    lineForm.getCreditAmount() == null ? BigDecimal.ZERO : lineForm.getCreditAmount());
            line.setDescription(lineForm.getDescription());
            line.setReference(lineForm.getReference());
            lines.add(line);
        }
        return lines;
    }

    private void applyHeader(JournalEntry entry, JournalEntryForm form) {
        entry.setEntryTime(form.getEntryTime() == null ? LocalTime.now().truncatedTo(ChronoUnit.MILLIS) : form.getEntryTime().truncatedTo(ChronoUnit.MILLIS));
        entry.setOtherDate(form.getOtherDate());
        entry.setHijriDate(form.getHijriDate());
        entry.setCurrencyCode(form.getCurrencyCode());
        entry.setExchangeRate(form.getExchangeRate() == null || form.getExchangeRate().compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ONE : form.getExchangeRate());
        entry.setDescription(clean(form.getDescription()));
        entry.setReference(clean(form.getReference()));
        entry.setReferenceNumber(clean(form.getReferenceNumber()));
        entry.setSanadNumber(clean(form.getSanadNumber()));
    }

    private JournalEntryLineForm toLineForm(JournalEntryLine line) {
        JournalEntryLineForm form = new JournalEntryLineForm();
        form.setId(line.getId());
        form.setAccountNumber(line.getAccount().getAccountNumber());
        form.setAccountName(line.getAccount().getName());
        form.setDebitAmount(line.getDebitAmount());
        form.setCreditAmount(line.getCreditAmount());
        form.setDescription(line.getDescription());
        form.setReference(line.getReference());
        return form;
    }

    private JournalEntry requiredEntry(long groupId, long journalNumber) {
        requireGroup(groupId);
        return journalEntryRepository.findByGroupIdAndJournalNumberWithLines(groupId, journalNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Journal not found"));
    }

    private void requireGroup(long groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Business group not found");
        }
    }

    private Long parseJournalNumber(String value) {
        if (value == null || value.isBlank()) {
            throw new JournalValidationException("journalNumber", "validation.required");
        }
        try {
            long number = Long.parseLong(value.trim());
            if (number < 1) {
                throw new JournalValidationException("journalNumber", "validation.positive");
            }
            return number;
        } catch (NumberFormatException exception) {
            throw new JournalValidationException("journalNumber", "journal.error.numberFormat");
        }
    }

    private String summary(JournalEntry entry) {
        return "groupId=" + entry.getGroupId() + "; journalNumber=" + entry.getJournalNumber()
                + "; status=" + entry.getStatus() + "; debits=" + entry.totalDebits()
                + "; credits=" + entry.totalCredits();
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static class JournalValidationException extends RuntimeException {
        private final String field;
        private final String messageKey;

        public JournalValidationException(String field, String messageKey) {
            this.field = field;
            this.messageKey = messageKey;
        }

        public String getField() {
            return field;
        }

        public String getMessageKey() {
            return messageKey;
        }
    }
}
