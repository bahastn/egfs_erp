package com.egfs.erp;

import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.security.domain.AppUser;
import com.egfs.erp.security.repository.AppUserRepository;
import com.egfs.erp.security.repository.AuditEventRepository;
import com.egfs.erp.testsupport.AccountPostgresFixtures;
import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "egfs.security.bootstrap-admin.enabled=true",
        "egfs.security.bootstrap-admin.username=admin",
        "egfs.security.bootstrap-admin.password=postgres-http-admin-password",
        "egfs.security.bootstrap-admin.display-name=PostgreSQL HTTP Administrator"
})
class PostgreSqlHttpIntegrationTest {

    private static final Pattern CSRF = Pattern.compile("<input[^>]*name=\"_csrf\"[^>]*value=\"([^\"]+)\"");
    private static final Pattern ARABIC_LINK = Pattern.compile("href=\"([^\"]+)\" lang=\"ar\"");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_accounts_http");
    }

    @LocalServerPort
    private int port;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private BusinessGroupRepository groupRepository;
    @Autowired
    private AppUserRepository userRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private AccountPostgresFixtures.Fixture fixture;
    private String baseUrl;
    private HttpClient client;

    @BeforeEach
    void setUp() {
        fixture = AccountPostgresFixtures.seed(accountRepository, groupRepository);
        baseUrl = "http://localhost:" + port;
        client = newClient();
    }

    @Test
    void applicationStartsAndLoginLogoutAssetsAndErrorsWorkOverHttp() throws Exception {
        HttpResponse<String> anonymous = get(url("/accounts", params()));
        assertThat(anonymous.statusCode()).isEqualTo(302);
        assertThat(anonymous.headers().firstValue("Location").orElseThrow()).contains("/login");

        HttpResponse<String> loginPage = get(baseUrl + "/login");
        assertThat(loginPage.statusCode()).isEqualTo(200);
        assertThat(loginPage.body()).contains("EGFS-ERP").contains("dir=\"ltr\"");

        HttpResponse<String> failedLogin = login("admin", "wrong-password");
        assertThat(failedLogin.statusCode()).isEqualTo(302);
        assertThat(failedLogin.headers().firstValue("Location").orElseThrow()).contains("/login?error");

        client = newClient();
        HttpResponse<String> login = login("admin", "postgres-http-admin-password");
        assertThat(login.statusCode()).isEqualTo(302);
        assertThat(login.headers().firstValue("Location").orElseThrow()).contains("/");

        HttpResponse<String> dashboard = get(url("/", params("groupId", fixture.main().getId())));
        assertThat(dashboard.statusCode()).isEqualTo(200);
        assertThat(dashboard.body()).contains("Recovered chart fixture").contains("Total accounts");
        assertThat(get(baseUrl + "/css/egfs.css").statusCode()).isEqualTo(200);
        assertThat(get(baseUrl + "/webjars/bootstrap/5.3.8/css/bootstrap.min.css").statusCode()).isEqualTo(200);
        assertThat(get(baseUrl + "/webjars/chart.js/4.6.3/dist/chart.umd.js").statusCode()).isEqualTo(200);

        String csrf = csrf(dashboard.body());
        HttpResponse<String> logout = postForm(baseUrl + "/logout", Map.of("_csrf", csrf));
        assertThat(logout.statusCode()).isEqualTo(302);
        assertThat(logout.headers().firstValue("Location").orElseThrow()).contains("/login?logout");
        assertThat(get(baseUrl + "/accounts").statusCode()).isEqualTo(302);
        assertThat(auditEventRepository.findByEventType("LOGIN_SUCCESS")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("LOGIN_FAILURE")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("LOGOUT")).isNotEmpty();
    }

    @Test
    void searchSuggestionsPaginationFilteringAndLocalesWorkOverHttp() throws Exception {
        login("admin", "postgres-http-admin-password");
        AccountPostgresFixtures.addPaginationAccounts(accountRepository, fixture.main());

        HttpResponse<String> search = get(url("/accounts", params(
                "groupId", fixture.main().getId(), "query", "cash register", "field", "ENGLISH_NAME",
                "activeOnly", "true", "size", "25")));
        assertThat(search.statusCode()).isEqualTo(200);
        assertThat(search.body()).contains("Cash Register").contains("data-suggestions-url=\"/accounts/suggestions\"")
                .contains("dir=\"ltr\"");

        HttpResponse<String> suggestions = getJson(url("/accounts/suggestions", params(
                "groupId", fixture.main().getId(), "query", "نقدية")));
        assertThat(suggestions.statusCode()).isEqualTo(200);
        assertThat(suggestions.headers().firstValue("Content-Type")).contains("application/json");
        assertThat(suggestions.body()).contains("\"accountNumber\":110").contains("Cash Register");

        HttpResponse<String> firstPage = get(url("/accounts", params(
                "groupId", fixture.main().getId(), "query", "Page", "field", "NAME", "size", "2", "page", "0")));
        HttpResponse<String> secondPage = get(url("/accounts", params(
                "groupId", fixture.main().getId(), "query", "Page", "field", "NAME", "size", "2", "page", "1")));
        assertThat(firstPage.statusCode()).isEqualTo(200);
        assertThat(firstPage.body()).contains("Page 0").contains("Page 1").contains("Page 1 of 3");
        assertThat(secondPage.statusCode()).isEqualTo(200);
        assertThat(secondPage.body()).contains("Page 2").contains("Page 3").contains("Page 2 of 3");

        HttpResponse<String> active = get(url("/accounts", params(
                "groupId", fixture.main().getId(), "query", "Page", "field", "NAME", "activeOnly", "true", "size", "25")));
        assertThat(active.body()).contains("Page 0").contains("Page 1").contains("Page 2")
                .doesNotContain("Page 3").doesNotContain("Page 4");

        Matcher arabicLink = ARABIC_LINK.matcher(firstPage.body());
        assertThat(arabicLink.find()).isTrue();
        String arabicUrl = arabicLink.group(1).replace("&amp;", "&");
        assertThat(arabicUrl).contains("groupId=" + fixture.main().getId()).contains("query=Page")
                .contains("field=NAME").contains("size=2").contains("page=0").contains("lang=ar");
        HttpResponse<String> arabic = get(baseUrl + arabicUrl);
        assertThat(arabic.statusCode()).isEqualTo(200);
        assertThat(arabic.body()).contains("dir=\"rtl\"");
        assertThat(arabic.headers().firstValue("Content-Language")).contains("ar");

        HttpResponse<String> invalidNumber = get(url("/accounts", params(
                "groupId", fixture.main().getId(), "query", "not-a-number", "field", "ACCOUNT_NUMBER", "lang", "en")));
        assertThat(invalidNumber.statusCode()).isEqualTo(200);
        assertThat(invalidNumber.body()).contains("No accounts match the current filters");
    }

    @Test
    void detailsHierarchyParentChildAndEmptyNavigationWorkOverHttp() throws Exception {
        login("admin", "postgres-http-admin-password");
        String parentPath = "/accounts/" + fixture.main().getId() + "/100";
        String childPath = "/accounts/" + fixture.main().getId() + "/110";

        HttpResponse<String> parent = get(baseUrl + parentPath);
        assertThat(parent.statusCode()).isEqualTo(200);
        assertThat(parent.body()).contains("الأصول").contains("النقدية").contains("105.25")
                .contains("Declared child count").contains("View level").contains(childPath);

        HttpResponse<String> child = get(baseUrl + childPath);
        assertThat(child.statusCode()).isEqualTo(200);
        assertThat(child.body()).contains("Cash Register").contains(parentPath).contains("Account currency");
        HttpResponse<String> followedParentLink = get(baseUrl + parentPath);
        assertThat(followedParentLink.statusCode()).isEqualTo(200);

        HttpResponse<String> tree = get(url("/accounts/tree", params("groupId", fixture.main().getId())));
        assertThat(tree.statusCode()).isEqualTo(200);
        assertThat(tree.body()).contains("الأصول").contains("النقدية").contains("حساب مفقود الأب")
                .contains("Accounts with missing parents").contains("Circular parent references")
                .contains("دورة أ").contains("دورة ب").contains("مرجع ذاتي").contains(childPath);

        HttpResponse<String> emptyTree = get(url("/accounts/tree", params("groupId", fixture.empty().getId())));
        assertThat(emptyTree.statusCode()).isEqualTo(200);
        assertThat(emptyTree.body()).contains("No accounts match the current filters");
    }

    @Test
    void groupAndAccountCrudWorkEndToEndOverRealHttp() throws Exception {
        login("admin", "postgres-http-admin-password");

        HttpResponse<String> groupFormPage = get(baseUrl + "/configuration/groups/new");
        assertThat(groupFormPage.statusCode()).isEqualTo(200);
        Map<String, String> groupForm = new LinkedHashMap<>();
        groupForm.put("_csrf", csrf(groupFormPage.body()));
        groupForm.put("code", "HTTP_GROUP");
        groupForm.put("name", "HTTP configured group");
        groupForm.put("baseCurrency", "7");
        groupForm.put("legacyGroupId", "9001");
        groupForm.put("subName", "HTTP recovered secondary name");
        groupForm.put("address1", "HTTP recovered address 1");
        groupForm.put("address2", "HTTP recovered address 2");
        groupForm.put("poBox", "87654321");
        groupForm.put("periodDescription", "HTTP recovered period");
        groupForm.put("periodStartingDate", "2025-01-01");
        groupForm.put("periodEndingDate", "2025-12-31");
        groupForm.put("defaultCurrency", "8");
        groupForm.put("vatPercent", "16.5");
        HttpResponse<String> createdGroup = postForm(baseUrl + "/configuration/groups", groupForm);
        assertThat(createdGroup.statusCode()).isEqualTo(302);
        String groupLocation = createdGroup.headers().firstValue("Location").orElseThrow();
        long groupId = Long.parseLong(UriComponentsBuilder.fromUriString(groupLocation).build()
                .getQueryParams().getFirst("groupId"));
        var configuredGroup = groupRepository.findById(groupId).orElseThrow();
        assertThat(configuredGroup.getLegacyGroupId()).isEqualTo(9001L);
        assertThat(configuredGroup.getSubName()).isEqualTo("HTTP recovered secondary name");
        assertThat(configuredGroup.getPeriodStartingDate()).hasToString("2025-01-01");
        assertThat(configuredGroup.getPeriodEndingDate()).hasToString("2025-12-31");
        assertThat(configuredGroup.getDefaultCurrency()).isEqualTo((short) 8);
        assertThat(configuredGroup.getVatPercent()).isEqualTo(16.5);
        assertThat(get(groupLocation).body()).contains("HTTP configured group").contains("Total accounts")
                .contains("HTTP recovered secondary name").contains("HTTP recovered address 1")
                .contains("HTTP recovered address 2").contains("87654321");
        assertThat(get(url("/configuration/groups", params("query", "HTTP_GROUP"))).body())
                .contains("HTTP recovered secondary name").contains("HTTP recovered period");

        HttpResponse<String> accountFormPage = get(baseUrl + "/accounts/" + groupId + "/new");
        assertThat(accountFormPage.statusCode()).isEqualTo(200);
        Map<String, String> accountForm = new LinkedHashMap<>();
        accountForm.put("_csrf", csrf(accountFormPage.body()));
        accountForm.put("accountNumber", "100");
        accountForm.put("name", "HTTP Root");
        accountForm.put("englishName", "HTTP Root EN");
        accountForm.put("accountType", "1");
        accountForm.put("currency", "7");
        accountForm.put("active", "true");
        accountForm.put("detailAccount", "false");
        accountForm.put("childCount", "1");
        accountForm.put("viewLevel", "0");
        accountForm.put("initialBalance", "12.3456");
        HttpResponse<String> createdAccount = postForm(baseUrl + "/accounts/" + groupId, accountForm);
        assertThat(createdAccount.statusCode()).isEqualTo(302);
        assertThat(createdAccount.headers().firstValue("Location").orElseThrow()).contains("/accounts/" + groupId + "/100");

        HttpResponse<String> details = get(baseUrl + "/accounts/" + groupId + "/100");
        assertThat(details.statusCode()).isEqualTo(200);
        assertThat(details.body()).contains("HTTP Root EN").contains("12.3456");

        HttpResponse<String> editPage = get(baseUrl + "/accounts/" + groupId + "/100/edit");
        assertThat(editPage.statusCode()).isEqualTo(200);
        Map<String, String> editForm = new LinkedHashMap<>(accountForm);
        editForm.put("_csrf", csrf(editPage.body()));
        editForm.put("name", "HTTP Root Updated");
        editForm.put("initialBalance", "15");
        HttpResponse<String> updated = postForm(baseUrl + "/accounts/" + groupId + "/100", editForm);
        assertThat(updated.statusCode()).isEqualTo(302);

        accountFormPage = get(baseUrl + "/accounts/" + groupId + "/new?fatherNumber=100");
        accountForm = new LinkedHashMap<>();
        accountForm.put("_csrf", csrf(accountFormPage.body()));
        accountForm.put("accountNumber", "110");
        accountForm.put("name", "HTTP Child");
        accountForm.put("fatherNumber", "100");
        accountForm.put("active", "true");
        accountForm.put("detailAccount", "true");
        assertThat(postForm(baseUrl + "/accounts/" + groupId, accountForm).statusCode()).isEqualTo(302);
        assertThat(get(url("/accounts", params("groupId", groupId, "query", "HTTP Root Updated"))).body())
                .contains("HTTP Root Updated");
        assertThat(get(url("/accounts/tree", params("groupId", groupId))).body())
                .contains("HTTP Root Updated").contains("HTTP Child");

        HttpResponse<String> blockedParentDelete = postForm(baseUrl + "/accounts/" + groupId + "/100/delete",
                Map.of("_csrf", csrf(details.body())));
        assertThat(blockedParentDelete.statusCode()).isEqualTo(302);
        assertThat(accountRepository.findByGroupIdAndAccountNumber(groupId, 100L)).isPresent();
        assertThat(postForm(baseUrl + "/accounts/" + groupId + "/110/delete",
                Map.of("_csrf", csrf(details.body()))).statusCode()).isEqualTo(302);
        assertThat(postForm(baseUrl + "/accounts/" + groupId + "/100/delete",
                Map.of("_csrf", csrf(details.body()))).statusCode()).isEqualTo(302);
        assertThat(accountRepository.findByGroupIdAndAccountNumber(groupId, 100L)).isEmpty();

        HttpResponse<String> groupsPage = get(url("/configuration/groups", params("query", "HTTP_GROUP")));
        assertThat(groupsPage.body()).contains("HTTP configured group");
        HttpResponse<String> deletedGroup = postForm(baseUrl + "/configuration/groups/" + groupId + "/delete",
                Map.of("_csrf", csrf(groupsPage.body())));
        assertThat(deletedGroup.statusCode()).isEqualTo(302);
        assertThat(groupRepository.findById(groupId)).isEmpty();
        assertThat(auditEventRepository.findByEventType("GROUP_CREATED")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("ACCOUNT_CREATED")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("ACCOUNT_UPDATED")).isNotEmpty();
        assertThat(auditEventRepository.findByEventType("ACCOUNT_DELETED")).isNotEmpty();
    }

    @Test
    void everyRenderedInternalNavigationLinkResolves() throws Exception {
        login("admin", "postgres-http-admin-password");
        Queue<String> pending = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        pending.add("/");
        pending.add("/accounts?groupId=" + fixture.main().getId());
        pending.add("/accounts/tree?groupId=" + fixture.main().getId());
        pending.add("/accounts/" + fixture.main().getId() + "/100");
        pending.add("/configuration/groups");
        Pattern links = Pattern.compile("href=\"([^\"]+)\"");

        while (!pending.isEmpty()) {
            String path = pending.remove();
            if (!visited.add(path)) {
                continue;
            }
            HttpResponse<String> response = get(baseUrl + path);
            assertThat(response.statusCode()).as("GET %s", path).isIn(200, 302);
            if (response.statusCode() != 200) {
                continue;
            }
            Matcher matcher = links.matcher(response.body());
            while (matcher.find()) {
                String link = matcher.group(1).replace("&amp;", "&");
                if (link.startsWith("/") && visited.size() + pending.size() < 100) {
                    pending.add(link);
                }
            }
        }
        assertThat(visited).hasSizeGreaterThan(10);
    }

    @Test
    void invalidAccountsGroupsAndSortsReturnControlledErrors() throws Exception {
        login("admin", "postgres-http-admin-password");

        HttpResponse<String> missing = get(baseUrl + "/accounts/" + fixture.main().getId() + "/99999");
        assertThat(missing.statusCode()).isEqualTo(404);
        assertThat(missing.body()).contains("Request error");
        assertThat(get(baseUrl + "/accounts/" + fixture.main().getId() + "/not-a-number").statusCode()).isEqualTo(400);
        assertThat(get(baseUrl + "/accounts/999999/100").statusCode()).isEqualTo(404);
        assertThat(get(url("/accounts", params("groupId", fixture.main().getId(),
                "sort", "accountNumber;drop table account"))).statusCode()).isEqualTo(400);
        assertThat(get(url("/accounts/tree", params("groupId", "999999"))).statusCode()).isEqualTo(404);
    }

    @Test
    void restrictedUserIsAuthenticatedButDeniedAccountsWorkflows() throws Exception {
        userRepository.findByUsernameIgnoreCase("restricted").orElseGet(() -> userRepository.save(
                new AppUser("restricted", "Restricted user", passwordEncoder.encode("restricted-test-password"))));
        HttpResponse<String> login = login("restricted", "restricted-test-password");
        assertThat(login.statusCode()).isEqualTo(302);

        assertThat(get(baseUrl + "/").statusCode()).isEqualTo(200);
        assertThat(get(baseUrl + "/accounts").statusCode()).isEqualTo(403);
        assertThat(get(baseUrl + "/accounts/tree").statusCode()).isEqualTo(403);
        assertThat(get(baseUrl + "/accounts/" + fixture.main().getId() + "/100").statusCode()).isEqualTo(403);
        client = newClient();
        assertThat(get(baseUrl + "/accounts").statusCode()).isEqualTo(302);
    }

    private HttpResponse<String> login(String username, String password) throws Exception {
        HttpResponse<String> page = get(baseUrl + "/login");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("_csrf", csrf(page.body()));
        form.put("username", username);
        form.put("password", password);
        return postForm(baseUrl + "/login", form);
    }

    private HttpClient newClient() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager()).connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    private HttpResponse<String> get(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().timeout(Duration.ofSeconds(20))
                .header("Accept", "text/html,application/xhtml+xml").build();
        return send(request);
    }

    private HttpResponse<String> getJson(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json").build();
        return send(request);
    }

    private HttpResponse<String> postForm(String url, Map<String, String> form) throws Exception {
        String body = form.entrySet().stream().map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return send(request);
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        System.out.println("HTTP_ENDPOINT " + response.statusCode() + " " + request.method() + " " + request.uri());
        return response;
    }

    private String csrf(String html) {
        Matcher matcher = CSRF.matcher(html);
        assertThat(matcher.find()).as("CSRF token in rendered form").isTrue();
        return matcher.group(1);
    }

    private String url(String path, MultiValueMap<String, String> parameters) {
        return UriComponentsBuilder.fromUriString(baseUrl).path(path).queryParams(parameters).build().encode().toUriString();
    }

    private MultiValueMap<String, String> params(Object... values) {
        MultiValueMap<String, String> parameters = new LinkedMultiValueMap<>();
        for (int index = 0; index < values.length; index += 2) {
            parameters.add(String.valueOf(values[index]), String.valueOf(values[index + 1]));
        }
        return parameters;
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
