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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "egfs.security.bootstrap-admin.enabled=true",
        "egfs.security.bootstrap-admin.username=admin",
        "egfs.security.bootstrap-admin.password=integration-only-password",
        "egfs.security.bootstrap-admin.display-name=Integration Administrator"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationWorkflowIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_test_application");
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
        account.setEnglishName("Operating Cash EN");
        account.setActive(true);
        account.setDetailAccount(true);
        account.setAccountType((short) 1);
        account.setCurrency((short) 1);
        account.setInitialBalance(new BigDecimal("100"));
        account.setDebitSum(new BigDecimal("25"));
        account.setCreditSum(new BigDecimal("20"));
        accountRepository.save(account);
    }

    @Test
    void anonymousUserIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/accounts")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void customLoginPageIsAvailable() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("EGFS-ERP")));
    }

    @Test
    void databaseBackedAdministratorCanLoginThroughRealSecurityChain() throws Exception {
        mvc.perform(post("/login").with(csrf()).param("username", "admin")
                        .param("password", "integration-only-password"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/"));

        assertThat(auditEventRepository.findByEventType("LOGIN_SUCCESS")).isNotEmpty();
    }

    @Test
    @WithMockUser(authorities = "ACCOUNT_READ")
    void dashboardAndAccountSearchRenderRealData() throws Exception {
        mvc.perform(get("/").param("groupId", group.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Main group")));

        mvc.perform(get("/accounts").param("groupId", group.getId().toString()).param("query", "Operating"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Operating Cash")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("105")));
    }

    @Test
    @WithMockUser(authorities = "ACCOUNT_READ")
    void accountDetailsAndHierarchyRenderRecoveredRelations() throws Exception {
        Account parent = accountRepository.findByGroupIdAndAccountNumber(group.getId(), 1001L).orElseThrow();
        parent.setChildCount((short) 1);
        accountRepository.save(parent);
        Account child = new Account(group.getId(), 1002L, "Cash Child");
        child.setFatherNumber(1001L);
        child.setActive(true);
        child.setInitialBalance(new BigDecimal("5"));
        child.setDebitSum(new BigDecimal("2"));
        child.setCreditSum(new BigDecimal("1"));
        accountRepository.save(child);

        mvc.perform(get("/accounts/{groupId}/{accountNumber}", group.getId(), 1001L))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Operating Cash")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Cash Child")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("105")));

        mvc.perform(get("/accounts/tree").param("groupId", group.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Operating Cash")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Cash Child")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Expand all")));
    }

    @Test
    @WithMockUser(authorities = "ACCOUNT_READ")
    void accountDetailsCannotCrossBusinessGroups() throws Exception {
        BusinessGroup emptyGroup = groupRepository.save(new BusinessGroup("EMPTY", "Empty group", (short) 1));

        mvc.perform(get("/accounts/{groupId}/{accountNumber}", emptyGroup.getId(), 1001L))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void detailsAndTreeRequireAccountPermission() throws Exception {
        mvc.perform(get("/accounts/tree")).andExpect(status().isForbidden());
        mvc.perform(get("/accounts/{groupId}/{accountNumber}", group.getId(), 1001L))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "ACCOUNT_READ")
    void accountSuggestionsUseFetchCompatibleJson() throws Exception {
        mvc.perform(get("/accounts/suggestions").param("groupId", group.getId().toString()).param("query", "Operating"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountNumber").value(1001))
                .andExpect(jsonPath("$[0].name").value("Operating Cash"));
    }

    @Test
    @WithMockUser
    void accountPermissionIsRequired() throws Exception {
        mvc.perform(get("/accounts")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "ACCOUNT_READ")
    void arabicLocaleUsesRtlLayout() throws Exception {
        mvc.perform(get("/accounts").param("lang", "ar"))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("dir=\"rtl\"")));
    }

    @Test
    @WithMockUser(authorities = "ACCOUNT_READ")
    void invalidSortIsRejected() throws Exception {
        mvc.perform(get("/accounts").param("sort", "accountNumber;drop table account"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void logoutRequiresCsrfAndIsAudited() throws Exception {
        mvc.perform(post("/logout")).andExpect(status().isForbidden());
        mvc.perform(post("/logout").with(csrf())).andExpect(status().is3xxRedirection());

        assertThat(auditEventRepository.findByEventType("LOGOUT")).isNotEmpty();
    }
}
