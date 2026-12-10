package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.domain.JournalEntry;
import com.egfs.erp.accounting.dto.JournalEntryForm;
import com.egfs.erp.accounting.dto.JournalEntryLineForm;
import com.egfs.erp.accounting.repository.JournalEntryRepository;
import com.egfs.erp.accounting.repository.JournalEntryLineRepository;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.security.repository.AuditEventRepository;
import com.egfs.erp.testsupport.AccountPostgresFixtures;
import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@WithMockUser(authorities = {"ACCOUNT_READ", "ACCOUNT_WRITE"})
class JournalEntryServiceTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_journal_service");
    }

    @Autowired
    private JournalEntryService journalService;
    @Autowired
    private JournalEntryRepository journalEntryRepository;
    @Autowired
    private JournalEntryLineRepository journalEntryLineRepository;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private BusinessGroupRepository groupRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;

    private AccountPostgresFixtures.Fixture fixture;

    @BeforeEach
    void setUp() {
        journalEntryLineRepository.deleteAll();
        journalEntryRepository.deleteAll();
        fixture = AccountPostgresFixtures.seed(accountRepository, groupRepository);
    }

    @Test
    void balancedJournalIsAcceptedAndPersisted() {
        JournalEntryForm form = validJournalForm(1L, "100.00", "100.00");

        long journalNumber = journalService.create(fixture.main().getId(), form, "tester");

        JournalEntry saved = journalService.find(fixture.main().getId(), journalNumber).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(JournalEntry.Status.PENDING);
        assertThat(saved.totalDebits()).isEqualByComparingTo("100.00");
        assertThat(saved.totalCredits()).isEqualByComparingTo("100.00");
        assertThat(auditEventRepository.findByEventType("JOURNAL_CREATED")).isNotEmpty();
    }

    @Test
    void unbalancedJournalIsRejected() {
        JournalEntryForm form = validJournalForm(2L, "100.00", "50.00");

        assertThatThrownBy(() -> journalService.create(fixture.main().getId(), form, "tester"))
                .isInstanceOf(JournalEntryService.JournalValidationException.class)
                .extracting(exception -> ((JournalEntryService.JournalValidationException) exception).getMessageKey())
                .isEqualTo("journal.error.unbalanced");

        assertThat(journalEntryRepository.findByGroupIdAndJournalNumber(fixture.main().getId(), 2L)).isEmpty();
    }

    @Test
    void emptyLinesAreRejected() {
        JournalEntryForm form = new JournalEntryForm();
        form.setJournalNumber("3");
        form.setEntryDate(LocalDate.now());
        form.setLines(List.of());

        assertThatThrownBy(() -> journalService.create(fixture.main().getId(), form, "tester"))
                .isInstanceOf(JournalEntryService.JournalValidationException.class)
                .extracting(exception -> ((JournalEntryService.JournalValidationException) exception).getMessageKey())
                .isEqualTo("journal.linesRequired");
    }

    @Test
    void lineWithBothDebitAndCreditIsRejected() {
        JournalEntryForm form = validJournalForm(4L, "100.00", "100.00");
        form.getLines().getFirst().setCreditAmount(new BigDecimal("10.00"));

        assertThatThrownBy(() -> journalService.create(fixture.main().getId(), form, "tester"))
                .isInstanceOf(JournalEntryService.JournalValidationException.class)
                .extracting(exception -> ((JournalEntryService.JournalValidationException) exception).getMessageKey())
                .isEqualTo("journal.error.bothSides");
    }

    @Test
    void lineWithNoAmountIsRejected() {
        JournalEntryForm form = validJournalForm(5L, "0", "100.00");
        form.getLines().getFirst().setDebitAmount(BigDecimal.ZERO);

        assertThatThrownBy(() -> journalService.create(fixture.main().getId(), form, "tester"))
                .isInstanceOf(JournalEntryService.JournalValidationException.class)
                .extracting(exception -> ((JournalEntryService.JournalValidationException) exception).getMessageKey())
                .isEqualTo("journal.error.noAmount");
    }

    @Test
    void accountFromOtherGroupIsRejected() {
        JournalEntryForm form = new JournalEntryForm();
        form.setJournalNumber("6");
        form.setEntryDate(LocalDate.now());
        JournalEntryLineForm line = new JournalEntryLineForm();
        line.setAccountNumber(120L);
        line.setDebitAmount(new BigDecimal("100.00"));
        form.setLines(List.of(line));

        assertThatThrownBy(() -> journalService.create(fixture.other().getId(), form, "tester"))
                .isInstanceOf(JournalEntryService.JournalValidationException.class)
                .extracting(exception -> ((JournalEntryService.JournalValidationException) exception).getMessageKey())
                .isEqualTo("journal.error.accountMissing");
    }

    @Test
    void nonDetailAccountIsRejected() {
        JournalEntryForm form = new JournalEntryForm();
        form.setJournalNumber("7");
        form.setEntryDate(LocalDate.now());
        JournalEntryLineForm debit = new JournalEntryLineForm();
        debit.setAccountNumber(100L);
        debit.setDebitAmount(new BigDecimal("100.00"));
        JournalEntryLineForm credit = new JournalEntryLineForm();
        credit.setAccountNumber(110L);
        credit.setCreditAmount(new BigDecimal("100.00"));
        form.setLines(List.of(debit, credit));

        assertThatThrownBy(() -> journalService.create(fixture.main().getId(), form, "tester"))
                .isInstanceOf(JournalEntryService.JournalValidationException.class)
                .extracting(exception -> ((JournalEntryService.JournalValidationException) exception).getMessageKey())
                .isEqualTo("journal.error.accountNotDetail");
    }

    @Test
    void groupIsolationEnforcedOnReadAndWrite() {
        long mainGroupId = fixture.main().getId();
        long otherGroupId = fixture.other().getId();
        long journalNumber = journalService.create(mainGroupId, validJournalForm(8L, "100.00", "100.00"), "tester");

        assertThat(journalService.find(otherGroupId, journalNumber)).isEmpty();
        assertThatThrownBy(() -> journalService.formFor(otherGroupId, journalNumber))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode().value()).isEqualTo(404));
    }

    @Test
    void postedTotalsAreCalculatedCorrectly() {
        long journalNumber = journalService.create(fixture.main().getId(), validJournalForm(9L, "250.50", "250.50"), "tester");

        journalService.post(fixture.main().getId(), journalNumber);

        JournalEntry posted = journalService.find(fixture.main().getId(), journalNumber).orElseThrow();
        assertThat(posted.getStatus()).isEqualTo(JournalEntry.Status.POSTED);
        assertThat(posted.totalDebits()).isEqualByComparingTo("250.50");
        assertThat(posted.totalCredits()).isEqualByComparingTo("250.50");
        assertThat(auditEventRepository.findByEventType("JOURNAL_POSTED")).isNotEmpty();
    }

    @Test
    void databaseFailureDoesNotLeavePartialJournal() {
        JournalEntryForm form = validJournalForm(10L, "1E+20", "1E+20");

        assertThatThrownBy(() -> journalService.create(fixture.main().getId(), form, "tester"))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(journalEntryRepository.findByGroupIdAndJournalNumber(fixture.main().getId(), 10L)).isEmpty();
    }

    @Test
    @WithMockUser(authorities = "ACCOUNT_READ")
    void unauthorizedWriteIsDenied() {
        assertThatThrownBy(() -> journalService.create(fixture.main().getId(), validJournalForm(11L, "10.00", "10.00"), "tester"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> journalService.post(fixture.main().getId(), 1L))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> journalService.delete(fixture.main().getId(), 1L))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void onlyPendingJournalsCanBeEditedOrDeleted() {
        long journalNumber = journalService.create(fixture.main().getId(), validJournalForm(12L, "100.00", "100.00"), "tester");
        journalService.post(fixture.main().getId(), journalNumber);

        JournalEntryForm updateForm = validJournalForm(12L, "200.00", "200.00");
        assertThatThrownBy(() -> journalService.update(fixture.main().getId(), journalNumber, updateForm))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode().value()).isEqualTo(409));
        assertThatThrownBy(() -> journalService.delete(fixture.main().getId(), journalNumber))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode().value()).isEqualTo(409));
    }

    private JournalEntryForm validJournalForm(long journalNumber, String debit, String credit) {
        JournalEntryForm form = new JournalEntryForm();
        form.setJournalNumber(String.valueOf(journalNumber));
        form.setEntryDate(LocalDate.now());
        JournalEntryLineForm debitLine = new JournalEntryLineForm();
        debitLine.setAccountNumber(110L);
        debitLine.setDebitAmount(new BigDecimal(debit));
        JournalEntryLineForm creditLine = new JournalEntryLineForm();
        creditLine.setAccountNumber(120L);
        creditLine.setCreditAmount(new BigDecimal(credit));
        form.setLines(List.of(debitLine, creditLine));
        return form;
    }
}
