package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.dto.AccountSearchCriteria;
import com.egfs.erp.accounting.dto.AccountSearchField;
import com.egfs.erp.accounting.dto.AccountSort;
import com.egfs.erp.accounting.dto.AccountView;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.domain.BusinessGroup;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import(AccountSearchService.class)
class AccountSearchServiceIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_test_search");
    }

    @Autowired
    private AccountSearchService service;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private BusinessGroupRepository groupRepository;

    private BusinessGroup firstGroup;
    private BusinessGroup secondGroup;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        groupRepository.deleteAll();
        firstGroup = groupRepository.save(new BusinessGroup("FIRST", "First group", (short) 1));
        secondGroup = groupRepository.save(new BusinessGroup("SECOND", "Second group", (short) 1));
        accountRepository.save(account(firstGroup, 1001L, "Cash register", "Cash", "+970-100"));
        accountRepository.save(account(firstGroup, 1002L, "100% Cash", "Percent", "+970-200"));
        accountRepository.save(account(firstGroup, 1003L, "100X Cash", "Other", "+970-300"));
        accountRepository.save(account(secondGroup, 1004L, "Cash register", "Second group cash", "+970-400"));
    }

    @Test
    void searchesNamesCaseInsensitivelyWithinSelectedGroup() {
        Page<AccountView> result = search(criteria("cash", AccountSearchField.NAME, 0, 25));

        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getContent()).extracting(AccountView::accountNumber)
                .containsExactlyInAnyOrder(1001L, 1002L, 1003L);
    }

    @Test
    void searchesAcrossRecoveredPhoneFields() {
        Account account = accountRepository.findAll().stream()
                .filter(item -> item.getAccountNumber().equals(1001L)).findFirst().orElseThrow();
        account.setFaxPhone("+970-999");
        accountRepository.save(account);

        Page<AccountView> result = search(criteria("999", AccountSearchField.PHONE, 0, 25));

        assertThat(result.getContent()).extracting(AccountView::accountNumber).containsExactly(1001L);
    }

    @Test
    void treatsPercentAsLiteralSearchText() {
        Page<AccountView> result = search(criteria("100%", AccountSearchField.NAME, 0, 25));

        assertThat(result.getContent()).extracting(AccountView::accountNumber).containsExactly(1002L);
    }

    @Test
    void invalidNumericSearchReturnsNoRowsInsteadOfThrowing() {
        Page<AccountView> result = search(criteria("not-a-number", AccountSearchField.ACCOUNT_NUMBER, 0, 25));

        assertThat(result).isEmpty();
    }

    @Test
    void returnsStableSortedPages() {
        Page<AccountView> result = search(new AccountSearchCriteria(firstGroup.getId(), "", AccountSearchField.NAME,
                false, 1, 2, AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC));

        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.getContent()).extracting(AccountView::accountNumber).containsExactly(1003L);
    }

    @Test
    void activeFilterDoesNotTreatNullAsActive() {
        Account inactive = account(firstGroup, 1005L, "Inactive", "Inactive", "none");
        inactive.setActive(false);
        accountRepository.save(inactive);

        Page<AccountView> result = search(new AccountSearchCriteria(firstGroup.getId(), "", AccountSearchField.NAME,
                true, 0, 25, AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC));

        assertThat(result.getContent()).allMatch(account -> Boolean.TRUE.equals(account.active()));
        assertThat(result.getContent()).extracting(AccountView::accountNumber).doesNotContain(1005L);
    }

    private Page<AccountView> search(AccountSearchCriteria criteria) {
        return service.search(criteria);
    }

    private AccountSearchCriteria criteria(String query, AccountSearchField field, int page, int size) {
        return new AccountSearchCriteria(firstGroup.getId(), query, field, false, page, size,
                AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC);
    }

    private Account account(BusinessGroup group, Long number, String name, String englishName, String phone) {
        Account account = new Account(group.getId(), number, name);
        account.setEnglishName(englishName);
        account.setHomePhone(phone);
        account.setActive(true);
        account.setDetailAccount(true);
        account.setAccountType((short) 1);
        account.setCurrency((short) 1);
        account.setInitialBalance(new BigDecimal("10"));
        account.setDebitSum(new BigDecimal("5"));
        account.setCreditSum(new BigDecimal("3"));
        return account;
    }
}
