package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.dto.AccountDetailsResult;
import com.egfs.erp.accounting.dto.AccountHierarchyNode;
import com.egfs.erp.accounting.dto.AccountHierarchyView;
import com.egfs.erp.accounting.dto.AccountSummary;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.domain.BusinessGroup;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import({AccountHierarchyService.class, AccountDetailsService.class})
class AccountHierarchyServiceIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_test_hierarchy");
    }

    @Autowired
    private AccountHierarchyService hierarchyService;
    @Autowired
    private AccountDetailsService detailsService;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private BusinessGroupRepository groupRepository;

    private BusinessGroup group;
    private BusinessGroup otherGroup;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        groupRepository.deleteAll();
        group = groupRepository.save(new BusinessGroup("MAIN", "Main group", (short) 1));
        otherGroup = groupRepository.save(new BusinessGroup("OTHER", "Other group", (short) 1));
        save(group, 100L, "Assets", 0L, (short) 2);
        save(group, 110L, "Cash", 100L, (short) 0);
        save(group, 120L, "Bank", 100L, (short) 0);
        Account liabilities = save(group, 200L, "Liabilities", null, (short) 0);
        liabilities.setInitialBalance(null);
        accountRepository.save(liabilities);
        save(group, 210L, "Negative root", -1L, (short) 0);
        save(group, 300L, "Orphan", 999L, (short) 0);
        save(group, 400L, "Cycle A", 410L, (short) 1);
        save(group, 410L, "Cycle B", 400L, (short) 1);
        save(group, 420L, "Child of cycle", 400L, (short) 0);
        save(group, 500L, "Self cycle", 500L, (short) 1);
        save(otherGroup, 600L, "Other group account", 0L, (short) 0);
    }

    @Test
    void buildsParentChildHierarchyInAccountNumberOrder() {
        AccountHierarchyView hierarchy = hierarchyService.hierarchy(group.getId());

        AccountHierarchyNode assets = findByNumber(hierarchy.roots(), 100L);
        assertThat(assets.children()).extracting(AccountHierarchyNode::accountNumber).containsExactly(110L, 120L);
        assertThat(assets.declaredChildCount()).isEqualTo((short) 2);
        assertThat(assets.balance()).isEqualByComparingTo("12");
    }

    @Test
    void appliesRecoveredRootRuleToNullZeroAndNegativeParentNumbers() {
        AccountHierarchyView hierarchy = hierarchyService.hierarchy(group.getId());

        assertThat(hierarchy.roots()).extracting(AccountHierarchyNode::accountNumber)
                .containsExactly(100L, 200L, 210L);
    }

    @Test
    void separatesOrphansAndCyclesWithoutDroppingAnyAccount() {
        AccountHierarchyView hierarchy = hierarchyService.hierarchy(group.getId());

        assertThat(hierarchy.orphans()).extracting(AccountHierarchyNode::accountNumber).containsExactly(300L);
        assertThat(hierarchy.cycles()).extracting(AccountHierarchyNode::accountNumber).containsExactly(400L, 410L, 500L);
        assertThat(findByNumber(hierarchy.cycles(), 400L).children())
                .extracting(AccountHierarchyNode::accountNumber).containsExactly(420L);
        assertThat(hierarchy.totalAccounts()).isEqualTo(10);
        assertThat(flatten(hierarchy.roots()).count() + flatten(hierarchy.orphans()).count()
                + flatten(hierarchy.cycles()).count()).isEqualTo(10);
        assertThat(flatten(hierarchy.roots())).extracting(AccountHierarchyNode::accountNumber).doesNotContain(600L);
    }

    @Test
    void detailsIncludeParentChildrenAndRecoveredBalanceAlgebra() {
        AccountDetailsResult assets = detailsService.find(group.getId(), 100L).orElseThrow();
        AccountDetailsResult cash = detailsService.find(group.getId(), 110L).orElseThrow();

        assertThat(assets.parent()).isNull();
        assertThat(assets.children()).extracting(AccountSummary::accountNumber).containsExactly(110L, 120L);
        assertThat(assets.account().balance()).isEqualByComparingTo("12");
        assertThat(cash.parent().accountNumber()).isEqualTo(100L);
        assertThat(detailsService.find(group.getId(), 300L).orElseThrow().parent()).isNull();
        assertThat(detailsService.find(group.getId(), 200L).orElseThrow().account().balance()).isNull();
    }

    @Test
    void enforcesGroupIdentityAndReturnsEmptyForUnknownAccount() {
        Optional<AccountDetailsResult> crossGroup = detailsService.find(group.getId(), 600L);

        assertThat(crossGroup).isEmpty();
        assertThat(detailsService.find(group.getId(), 99999L)).isEmpty();
        assertThat(detailsService.find(otherGroup.getId(), 600L)).isPresent();
    }

    private AccountHierarchyNode findByNumber(List<AccountHierarchyNode> nodes, long number) {
        return flatten(nodes).filter(node -> node.accountNumber() == number).findFirst().orElseThrow();
    }

    private Stream<AccountHierarchyNode> flatten(List<AccountHierarchyNode> nodes) {
        return nodes.stream().flatMap(node -> Stream.concat(Stream.of(node), flatten(node.children())));
    }

    private Account save(BusinessGroup group, long number, String name, Long father, short childCount) {
        Account account = new Account(group.getId(), number, name);
        account.setEnglishName(name + " EN");
        account.setFatherNumber(father);
        account.setChildCount(childCount);
        account.setActive(true);
        account.setAccountType((short) 1);
        account.setCurrency((short) 1);
        account.setInitialBalance(new BigDecimal("10"));
        account.setDebitSum(new BigDecimal("5"));
        account.setCreditSum(new BigDecimal("3"));
        return accountRepository.save(account);
    }
}
