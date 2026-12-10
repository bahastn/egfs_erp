package com.egfs.erp;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.dto.AccountDetailsResult;
import com.egfs.erp.accounting.dto.AccountForm;
import com.egfs.erp.accounting.dto.AccountHierarchyNode;
import com.egfs.erp.accounting.dto.AccountHierarchyView;
import com.egfs.erp.accounting.dto.AccountSearchCriteria;
import com.egfs.erp.accounting.dto.AccountSearchField;
import com.egfs.erp.accounting.dto.AccountSort;
import com.egfs.erp.accounting.dto.AccountSummary;
import com.egfs.erp.accounting.dto.AccountView;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.accounting.service.AccountDetailsService;
import com.egfs.erp.accounting.service.AccountHierarchyService;
import com.egfs.erp.accounting.service.AccountManagementService;
import com.egfs.erp.accounting.service.AccountSearchService;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.organization.service.BusinessGroupService;
import com.egfs.erp.testsupport.AccountPostgresFixtures;
import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@WithMockUser(authorities = "ACCOUNT_READ")
class PostgreSqlAccountsIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_accounts_service");
    }

    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private BusinessGroupRepository groupRepository;
    @Autowired
    private AccountSearchService searchService;
    @Autowired
    private AccountDetailsService detailsService;
    @Autowired
    private AccountHierarchyService hierarchyService;
    @Autowired
    private AccountManagementService managementService;
    @Autowired
    private BusinessGroupService businessGroupService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private Flyway flyway;

    private AccountPostgresFixtures.Fixture fixture;

    @BeforeEach
    void setUp() {
        fixture = AccountPostgresFixtures.seed(accountRepository, groupRepository);
    }

    @Test
    void migrationsRunInOrderOnRealPostgreSqlAndIdentitySequencesAdvance() {
        List<String> versions = Arrays.stream(flyway.info().applied()).map(info -> info.getVersion().getVersion()).toList();
        String version = jdbcTemplate.queryForObject("SELECT version()", String.class);
        String database = jdbcTemplate.queryForObject("SELECT current_database()", String.class);
        Long roleId = jdbcTemplate.queryForObject(
                "INSERT INTO app_role (code, name) VALUES ('SEQUENCE_TEST', 'Sequence test') RETURNING id", Long.class);
        Long permissionId = jdbcTemplate.queryForObject(
                "INSERT INTO app_permission (code, description) VALUES ('SEQUENCE_TEST', 'Sequence test') RETURNING id", Long.class);
        String balanceType = jdbcTemplate.queryForObject("SELECT data_type FROM information_schema.columns "
                + "WHERE table_name = 'account' AND column_name = 'initial_balance'", String.class);

        System.out.println("POSTGRES_TEST_VERSION=" + version);
        System.out.println("POSTGRES_TEST_DATABASE=" + database);
        System.out.println("FLYWAY_APPLIED_VERSIONS=" + versions);
        assertThat(versions).containsExactly("1", "2", "3", "4", "5", "6", "7");
        assertThat(database).isEqualTo("egfs_accounts_service");
        assertThat(version).contains("PostgreSQL 16.16");
        assertThat(roleId).isGreaterThan(1L);
        assertThat(permissionId).isGreaterThan(1L);
        assertThat(balanceType).isEqualTo("numeric");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pg_constraint WHERE conname = 'uk_account_group_number'",
                Long.class)).isEqualTo(1L);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM app_permission "
                + "WHERE code IN ('GROUP_WRITE', 'ACCOUNT_WRITE')", Long.class)).isEqualTo(2L);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM app_role_permission rp "
                + "JOIN app_role r ON r.id = rp.role_id JOIN app_permission p ON p.id = rp.permission_id "
                + "WHERE r.code = 'ADMIN' AND p.code IN ('GROUP_WRITE', 'ACCOUNT_WRITE')", Long.class)).isEqualTo(2L);
    }

    @Test
    void allRecoveredSearchModesWorkWithGroupIsolation() {
        assertThat(search("110", AccountSearchField.ACCOUNT_NUMBER).getContent())
                .extracting(AccountView::accountNumber).containsExactly(110L);
        assertThat(search("نقدية", AccountSearchField.NAME).getContent())
                .extracting(AccountView::accountNumber).containsExactly(110L);
        assertThat(search("cash register", AccountSearchField.ENGLISH_NAME).getContent())
                .extracting(AccountView::accountNumber).containsExactly(110L);
        assertThat(search("970-112", AccountSearchField.PHONE).getContent())
                .extracting(AccountView::accountNumber).containsExactly(110L);
        assertThat(search("123456789", AccountSearchField.WORK_VAT_NUMBER).getContent())
                .extracting(AccountView::accountNumber).containsExactly(110L);
        assertThat(search("غزة", AccountSearchField.ADDRESS).getContent())
                .extracting(AccountView::accountNumber).containsExactly(110L);
        assertThat(search("cash register", AccountSearchField.ENGLISH_NAME).getTotalElements()).isEqualTo(1);
    }

    @Test
    void paginationFilteringLiteralWildcardsEmptyAndInvalidNumbersWork() {
        AccountPostgresFixtures.addPaginationAccounts(accountRepository, fixture.main());
        Account percent = new Account(fixture.main().getId(), 800L, "100% Cash");
        percent.setActive(true);
        accountRepository.save(percent);
        Account other = new Account(fixture.main().getId(), 801L, "100X Cash");
        other.setActive(true);
        accountRepository.save(other);

        Page<AccountView> firstPage = searchService.search(new AccountSearchCriteria(fixture.main().getId(), "Page",
                AccountSearchField.NAME, false, 0, 2, AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC));
        Page<AccountView> secondPage = searchService.search(new AccountSearchCriteria(fixture.main().getId(), "Page",
                AccountSearchField.NAME, false, 1, 2, AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC));
        Page<AccountView> active = searchService.search(new AccountSearchCriteria(fixture.main().getId(), "Page",
                AccountSearchField.NAME, true, 0, 25, AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC));

        assertThat(firstPage.getTotalElements()).isEqualTo(5);
        assertThat(firstPage.getTotalPages()).isEqualTo(3);
        assertThat(firstPage.getContent()).extracting(AccountView::accountNumber).containsExactly(700L, 701L);
        assertThat(secondPage.getContent()).extracting(AccountView::accountNumber).containsExactly(702L, 703L);
        assertThat(active.getTotalElements()).isEqualTo(3);
        assertThat(search("100%", AccountSearchField.NAME).getContent())
                .extracting(AccountView::accountNumber).containsExactly(800L);
        assertThat(search("no-such-account", AccountSearchField.NAME)).isEmpty();
        assertThat(search("not-a-number", AccountSearchField.ACCOUNT_NUMBER)).isEmpty();
        assertThat(search("999999999999999999999999", AccountSearchField.ACCOUNT_NUMBER)).isEmpty();
    }

    @Test
    void detailsBalancesRelationsAndHierarchyFieldsMatchPostgreSqlMappings() {
        AccountDetailsResult assets = detailsService.find(fixture.main().getId(), 100L).orElseThrow();
        AccountDetailsResult cash = detailsService.find(fixture.main().getId(), 110L).orElseThrow();

        assertThat(assets.children()).extracting(AccountSummary::accountNumber).containsExactly(110L, 120L);
        assertThat(assets.account().childCount()).isEqualTo((short) 2);
        assertThat(assets.account().viewLevel()).isEqualTo((short) 1);
        assertThat(assets.account().balance()).isEqualByComparingTo("105.25");
        assertThat(assets.account().accountCurrencyBalance()).isEqualByComparingTo("55");
        assertThat(cash.parent().accountNumber()).isEqualTo(100L);
        assertThat(cash.account().balance()).isEqualByComparingTo("12");
        assertThat(cash.account().accountCurrencyBalance()).isEqualByComparingTo("25");
        assertThat(cash.account().currency()).isEqualTo((short) 2);
        assertThat(detailsService.find(fixture.main().getId(), 200L).orElseThrow().account().balance()).isNull();
        assertThat(detailsService.find(fixture.other().getId(), 100L)).isEmpty();
        assertThat(detailsService.find(fixture.main().getId(), 99999L)).isEmpty();
    }

    @Test
    void hierarchyHandlesRecoveredRootsAndDefensiveRelationshipChecks() {
        AccountHierarchyView hierarchy = hierarchyService.hierarchy(fixture.main().getId());

        assertThat(hierarchy.roots()).extracting(AccountHierarchyNode::accountNumber).containsExactly(100L, 200L, 210L);
        assertThat(hierarchy.orphans()).extracting(AccountHierarchyNode::accountNumber).containsExactly(300L);
        assertThat(hierarchy.cycles()).extracting(AccountHierarchyNode::accountNumber).containsExactly(400L, 410L, 500L);
        assertThat(find(hierarchy.roots(), 100L).children()).extracting(AccountHierarchyNode::accountNumber)
                .containsExactly(110L, 120L);
        assertThat(find(hierarchy.cycles(), 400L).children()).extracting(AccountHierarchyNode::accountNumber)
                .containsExactly(420L);
        assertThat(find(hierarchy.roots(), 100L).viewLevel()).isEqualTo((short) 1);
        assertThat(hierarchy.totalAccounts()).isEqualTo(10);
        assertThat(hierarchyService.hierarchy(fixture.other().getId()).totalAccounts()).isEqualTo(1);
    }

    @Test
    void emptyGroupAndMissingParentDetailsRemainExplicit() {
        AccountHierarchyView empty = hierarchyService.hierarchy(fixture.empty().getId());
        AccountDetailsResult orphan = detailsService.find(fixture.main().getId(), 300L).orElseThrow();

        assertThat(empty.totalAccounts()).isZero();
        assertThat(empty.roots()).isEmpty();
        assertThat(orphan.parent()).isNull();
        assertThat(orphan.account().fatherNumber()).isEqualTo(999L);
    }

    @Test
    @WithMockUser
    void accountPermissionIsEnforcedAtServiceLayer() {
        AccountSearchCriteria criteria = new AccountSearchCriteria(fixture.main().getId(), "", AccountSearchField.NAME,
                false, 0, 25, AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC);

        assertThatThrownBy(() -> searchService.search(criteria)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> detailsService.find(fixture.main().getId(), 100L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> hierarchyService.hierarchy(fixture.main().getId())).isInstanceOf(AccessDeniedException.class);
        AccountForm form = new AccountForm();
        form.setAccountNumber(999L);
        form.setName("Denied account");
        assertThatThrownBy(() -> managementService.create(fixture.main().getId(), form)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> managementService.formFor(fixture.main().getId(), 100L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> managementService.delete(fixture.main().getId(), 100L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> businessGroupService.managedGroups("")).isInstanceOf(AccessDeniedException.class);
    }

    private Page<AccountView> search(String query, AccountSearchField field) {
        return searchService.search(new AccountSearchCriteria(fixture.main().getId(), query, field,
                false, 0, 25, AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC));
    }

    private AccountHierarchyNode find(List<AccountHierarchyNode> nodes, long number) {
        return nodes.stream().filter(node -> node.accountNumber() == number).findFirst().orElseThrow();
    }
}
