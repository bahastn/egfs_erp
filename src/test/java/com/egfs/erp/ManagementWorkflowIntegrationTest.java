package com.egfs.erp;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.domain.BusinessGroup;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.security.repository.AuditEventRepository;
import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "egfs.security.bootstrap-admin.enabled=true",
        "egfs.security.bootstrap-admin.username=admin",
        "egfs.security.bootstrap-admin.password=integration-only-password",
        "egfs.security.bootstrap-admin.display-name=Integration Administrator"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ManagementWorkflowIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_test_management");
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private BusinessGroupRepository groupRepository;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;

    private BusinessGroup group;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        groupRepository.deleteAll();
        group = groupRepository.save(new BusinessGroup("MAIN", "Main group", (short) 1));
        Account account = new Account(group.getId(), 1001L, "Operating Cash");
        account.setActive(true);
        account.setDetailAccount(true);
        accountRepository.save(account);
    }

    @Test
    @WithMockUser(authorities = "GROUP_WRITE")
    void emptyDashboardLeadsToRealGroupCreationWithoutSeedData() throws Exception {
        accountRepository.deleteAll();
        groupRepository.deleteAll();

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No business groups are available")))
                .andExpect(content().string(containsString("/configuration/groups/new")));

        mvc.perform(post("/configuration/groups").with(csrf())
                        .param("code", "USER_GROUP").param("name", "User configured group").param("baseCurrency", "2"))
                .andExpect(status().is3xxRedirection());
        BusinessGroup created = groupRepository.findAll().getFirst();
        assertThat(created.getCode()).isEqualTo("USER_GROUP");
        assertThat(created.getSubName()).isNull();
        assertThat(created.getPeriodStartingDate()).isNull();
        assertThat(created.getVatPercent()).isNull();

        mvc.perform(get("/").param("groupId", created.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("User configured group")))
                .andExpect(content().string(containsString("Total accounts")));
    }

    @Test
    @WithMockUser(authorities = {"GROUP_WRITE", "ACCOUNT_READ"})
    void groupSearchCreateEditValidationAndDeleteWork() throws Exception {
        mvc.perform(get("/configuration/groups").param("query", "Main"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Main group")));
        mvc.perform(get("/configuration/groups/new"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Create business group")));

        mvc.perform(post("/configuration/groups").with(csrf())
                        .param("code", "EMPTY").param("name", "Empty group").param("baseCurrency", "1"))
                .andExpect(status().is3xxRedirection());
        BusinessGroup empty = groupRepository.findAllByOrderByNameAsc().stream()
                .filter(item -> item.getCode().equals("EMPTY")).findFirst().orElseThrow();

        mvc.perform(get("/configuration/groups/{id}/edit", empty.getId()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Empty group")));
        mvc.perform(post("/configuration/groups/{id}", empty.getId()).with(csrf())
                        .param("code", "EMPTY_EDITED").param("name", "Edited empty group").param("baseCurrency", "3")
                        .param("legacyGroupId", "9001").param("subName", "Recovered secondary name")
                        .param("address1", "First address").param("emailAddress", "group@example.test")
                        .param("periodDescription", "Controlled period").param("periodStartingDate", "2025-01-01")
                        .param("periodEndingDate", "2025-12-31").param("vatId", "1234")
                        .param("defaultCurrency", "4").param("vatPercent", "16.5")
                        .param("itDeductAmount", "2.25").param("taxDepartment", "Recovered tax department"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/configuration/groups"));
        BusinessGroup edited = groupRepository.findById(empty.getId()).orElseThrow();
        assertThat(edited.getName()).isEqualTo("Edited empty group");
        assertThat(edited.getLegacyGroupId()).isEqualTo(9001L);
        assertThat(edited.getSubName()).isEqualTo("Recovered secondary name");
        assertThat(edited.getAddress1()).isEqualTo("First address");
        assertThat(edited.getEmailAddress()).isEqualTo("group@example.test");
        assertThat(edited.getPeriodStartingDate()).hasToString("2025-01-01");
        assertThat(edited.getPeriodEndingDate()).hasToString("2025-12-31");
        assertThat(edited.getDefaultCurrency()).isEqualTo((short) 4);
        assertThat(edited.getVatPercent()).isEqualTo(16.5);
        assertThat(edited.getItDeductAmount()).isEqualTo(2.25);
        mvc.perform(get("/configuration/groups").param("query", "EMPTY_EDITED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Recovered secondary name")))
                .andExpect(content().string(containsString("Controlled period")));

        mvc.perform(post("/configuration/groups").with(csrf())
                        .param("code", "main").param("name", "Duplicate code"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("already in use")));
        mvc.perform(post("/configuration/groups/{id}/delete", group.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/configuration/groups"));
        assertThat(groupRepository.existsById(group.getId())).isTrue();

        mvc.perform(post("/configuration/groups/{id}/delete", empty.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/configuration/groups"));
        assertThat(groupRepository.existsById(empty.getId())).isFalse();
        assertThat(auditEventRepository.findByEventType("GROUP_CREATED")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("GROUP_UPDATED")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("GROUP_DELETED")).isNotEmpty();
    }

    @Test
    @WithMockUser(authorities = {"ACCOUNT_READ", "ACCOUNT_WRITE"})
    void accountCreateEditSearchDetailsAndDeleteWork() throws Exception {
        mvc.perform(get("/accounts/{groupId}/new", group.getId()).param("fatherNumber", "1001"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Create account")))
                .andExpect(content().string(containsString("value=\"1001\"")));

        mvc.perform(post("/accounts/{groupId}", group.getId()).with(csrf())
                        .param("accountNumber", "1002").param("name", "Cash Child")
                        .param("englishName", "Cash Child EN").param("fatherNumber", "1001")
                        .param("active", "true").param("detailAccount", "true")
                        .param("initialBalance", "10.25").param("accountCurrencyInitialBalance", "20.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/" + group.getId() + "/1002"));
        assertThat(accountRepository.findByGroupIdAndAccountNumber(group.getId(), 1002L)).isPresent();

        mvc.perform(get("/accounts").param("groupId", group.getId().toString()).param("query", "Cash Child"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Cash Child EN")));
        mvc.perform(get("/accounts/{groupId}/{number}", group.getId(), 1002L))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Operating Cash")));
        mvc.perform(get("/accounts/{groupId}/{number}/edit", group.getId(), 1002L))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Edit account")));
        Account beforeEdit = accountRepository.findByGroupIdAndAccountNumber(group.getId(), 1002L).orElseThrow();
        beforeEdit.setDebitSum(new BigDecimal("40"));
        beforeEdit.setCreditSum(new BigDecimal("5"));
        accountRepository.save(beforeEdit);

        mvc.perform(post("/accounts/{groupId}/{number}", group.getId(), 1002L).with(csrf())
                        .param("accountNumber", "9999").param("name", "Updated Cash Child")
                        .param("englishName", "Updated Cash Child EN").param("fatherNumber", "1001")
                        .param("active", "true").param("detailAccount", "true").param("initialBalance", "11"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/" + group.getId() + "/1002"));
        Account updated = accountRepository.findByGroupIdAndAccountNumber(group.getId(), 1002L).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Updated Cash Child");
        assertThat(updated.getDebitSum()).isEqualByComparingTo("40");
        assertThat(updated.getCreditSum()).isEqualByComparingTo("5");
        assertThat(accountRepository.findByGroupIdAndAccountNumber(group.getId(), 9999L)).isEmpty();

        mvc.perform(post("/accounts/{groupId}/{number}/delete", group.getId(), 1001L).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/" + group.getId() + "/1001"));
        assertThat(accountRepository.findByGroupIdAndAccountNumber(group.getId(), 1001L)).isPresent();

        mvc.perform(post("/accounts/{groupId}/{number}/delete", group.getId(), 1002L).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/accounts?groupId=" + group.getId()));
        assertThat(accountRepository.findByGroupIdAndAccountNumber(group.getId(), 1002L)).isEmpty();
        mvc.perform(get("/accounts/{groupId}/{number}", group.getId(), 1002L)).andExpect(status().isNotFound());
        assertThat(auditEventRepository.findByEventType("ACCOUNT_CREATED")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("ACCOUNT_UPDATED")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("ACCOUNT_DELETED")).isNotEmpty();
    }

    @Test
    @WithMockUser(authorities = {"ACCOUNT_READ", "ACCOUNT_WRITE"})
    void accountValidationRejectsDuplicateMissingParentSelfAndCycles() throws Exception {
        mvc.perform(post("/accounts/{groupId}", group.getId()).with(csrf())
                        .param("accountNumber", "1001").param("name", "Duplicate"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("already exists")));
        mvc.perform(post("/accounts/{groupId}", group.getId()).with(csrf())
                        .param("accountNumber", "1002").param("name", "Missing parent").param("fatherNumber", "9999"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("does not exist")));
        mvc.perform(post("/accounts/{groupId}", group.getId()).with(csrf())
                        .param("accountNumber", "1002").param("name", "Self parent").param("fatherNumber", "1002"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("own parent")));
        mvc.perform(post("/accounts/{groupId}", group.getId()).with(csrf())
                        .param("accountNumber", "").param("name", ""))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Correct the highlighted fields")));

        Account child = new Account(group.getId(), 1002L, "Child");
        child.setFatherNumber(1001L);
        accountRepository.save(child);
        mvc.perform(post("/accounts/{groupId}/{number}", group.getId(), 1001L).with(csrf())
                        .param("accountNumber", "1001").param("name", "Operating Cash").param("fatherNumber", "1002"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("circular hierarchy")));
        assertThat(accountRepository.findByGroupIdAndAccountNumber(group.getId(), 1001L).orElseThrow()
                .getFatherNumber()).isNull();
    }

    @Test
    @WithMockUser(authorities = {"ACCOUNT_READ", "ACCOUNT_WRITE", "GROUP_WRITE"})
    void allCurrentManagementRoutesRenderWithoutTemplateOrMappingErrors() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/accounts")).andExpect(status().isOk());
        mvc.perform(get("/accounts/tree")).andExpect(status().isOk());
        mvc.perform(get("/accounts/{groupId}/{number}", group.getId(), 1001L)).andExpect(status().isOk());
        mvc.perform(get("/accounts/{groupId}/new", group.getId())).andExpect(status().isOk());
        mvc.perform(get("/accounts/{groupId}/{number}/edit", group.getId(), 1001L)).andExpect(status().isOk());
        mvc.perform(get("/configuration")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/configuration/groups"));
        mvc.perform(get("/configuration/groups")).andExpect(status().isOk());
        mvc.perform(get("/configuration/groups/new")).andExpect(status().isOk());
        mvc.perform(get("/configuration/groups/{id}/edit", group.getId())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "ACCOUNT_READ")
    void mutationsRequireWritePermissionsAndCsrf() throws Exception {
        mvc.perform(get("/configuration/groups")).andExpect(status().isForbidden());
        mvc.perform(get("/accounts/{groupId}/new", group.getId())).andExpect(status().isForbidden());
        mvc.perform(post("/configuration/groups").param("code", "NO_WRITE").param("name", "No write"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/accounts/{groupId}", group.getId()).with(csrf())
                        .param("accountNumber", "1002").param("name", "No write"))
                .andExpect(status().isForbidden());
        assertThat(accountRepository.count()).isEqualTo(1);
    }

    @Test
    @WithMockUser(authorities = {"ACCOUNT_WRITE", "GROUP_WRITE"})
    void writeEndpointsRejectRequestsWithoutCsrf() throws Exception {
        mvc.perform(post("/accounts/{groupId}", group.getId())
                        .param("accountNumber", "1002").param("name", "No CSRF"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/configuration/groups").param("code", "NO_CSRF").param("name", "No CSRF"))
                .andExpect(status().isForbidden());
        assertThat(accountRepository.count()).isEqualTo(1);
        assertThat(groupRepository.count()).isEqualTo(1);
    }
}
