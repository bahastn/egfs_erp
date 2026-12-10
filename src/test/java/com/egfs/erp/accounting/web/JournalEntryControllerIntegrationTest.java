package com.egfs.erp.accounting.web;

import com.egfs.erp.accounting.domain.JournalEntry;
import com.egfs.erp.accounting.repository.JournalEntryRepository;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.security.domain.AppUser;
import com.egfs.erp.security.domain.Role;
import com.egfs.erp.security.repository.AppUserRepository;
import com.egfs.erp.security.repository.RoleRepository;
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

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "egfs.security.bootstrap-admin.enabled=true",
        "egfs.security.bootstrap-admin.username=admin",
        "egfs.security.bootstrap-admin.password=journal-http-admin-password",
        "egfs.security.bootstrap-admin.display-name=Journal HTTP Administrator"
})
class JournalEntryControllerIntegrationTest {

    private static final Pattern CSRF = Pattern.compile("<input[^>]*name=\"_csrf\"[^>]*value=\"([^\"]+)\"");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_journal_http");
    }

    @LocalServerPort
    private int port;
    @Autowired
    private JournalEntryRepository journalEntryRepository;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private BusinessGroupRepository groupRepository;
    @Autowired
    private AppUserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private AccountPostgresFixtures.Fixture fixture;
    private String baseUrl;
    private HttpClient client;

    @BeforeEach
    void setUp() {
        journalEntryRepository.deleteAll();
        fixture = AccountPostgresFixtures.seed(accountRepository, groupRepository);
        createReadOnlyUser();
        baseUrl = "http://localhost:" + port;
        client = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
    }

    private void createReadOnlyUser() {
        if (userRepository.findByUsernameIgnoreCase("readonly").isPresent()) {
            return;
        }
        Role readRole = roleRepository.findByCode("READONLY")
                .orElseGet(() -> roleRepository.save(new Role("READONLY", "Read-only user")));
        AppUser user = new AppUser("readonly", "Read-only user", passwordEncoder.encode("readonly-password"));
        user.getRoles().add(readRole);
        userRepository.save(user);
    }

    @Test
    void journalCrudAndPostWorkOverHttp() throws Exception {
        login("admin", "journal-http-admin-password");

        HttpResponse<String> list = get(baseUrl + "/journals/" + fixture.main().getId());
        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(list.body()).contains("No journal entries found").contains("dir=\"ltr\"");

        HttpResponse<String> formPage = get(baseUrl + "/journals/" + fixture.main().getId() + "/new");
        assertThat(formPage.statusCode()).isEqualTo(200);
        String csrf = csrf(formPage.body());

        Map<String, String> createForm = new LinkedHashMap<>();
        createForm.put("_csrf", csrf);
        createForm.put("journalNumber", "100");
        createForm.put("entryDate", "2026-12-10");
        createForm.put("exchangeRate", "1");
        createForm.put("description", "HTTP test journal");
        createForm.put("lines[0].accountNumber", "110");
        createForm.put("lines[0].debitAmount", "500.00");
        createForm.put("lines[0].description", "HTTP debit");
        createForm.put("lines[1].accountNumber", "120");
        createForm.put("lines[1].creditAmount", "500.00");
        createForm.put("lines[1].description", "HTTP credit");

        HttpResponse<String> created = postForm(baseUrl + "/journals/" + fixture.main().getId(), createForm);
        assertThat(created.statusCode()).isEqualTo(302);
        assertThat(created.headers().firstValue("Location").orElseThrow()).contains("/journals/" + fixture.main().getId() + "/100");

        HttpResponse<String> details = get(baseUrl + "/journals/" + fixture.main().getId() + "/100");
        assertThat(details.statusCode()).isEqualTo(200);
        assertThat(details.body()).contains("HTTP test journal").contains("500.00").contains("Pending");

        JournalEntry saved = journalEntryRepository.findByGroupIdAndJournalNumberWithLines(fixture.main().getId(), 100L).orElseThrow();
        assertThat(saved.totalDebits()).isEqualByComparingTo("500.00");
        assertThat(saved.totalCredits()).isEqualByComparingTo("500.00");

        Map<String, String> unbalancedForm = new LinkedHashMap<>(createForm);
        unbalancedForm.put("journalNumber", "101");
        unbalancedForm.put("lines[1].creditAmount", "400.00");
        HttpResponse<String> unbalanced = postForm(baseUrl + "/journals/" + fixture.main().getId(), unbalancedForm);
        assertThat(unbalanced.statusCode()).isEqualTo(200);
        assertThat(unbalanced.body()).contains("Total debits must equal total credits");

        Map<String, String> postForm = Map.of("_csrf", csrf(details.body()));
        HttpResponse<String> posted = postForm(baseUrl + "/journals/" + fixture.main().getId() + "/100/post", postForm);
        assertThat(posted.statusCode()).isEqualTo(302);

        HttpResponse<String> postedDetails = get(baseUrl + "/journals/" + fixture.main().getId() + "/100");
        assertThat(postedDetails.body()).contains("Posted");

        HttpResponse<String> editPage = get(baseUrl + "/journals/" + fixture.main().getId() + "/100/edit");
        assertThat(editPage.statusCode()).isEqualTo(409);
    }

    @Test
    void unbalancedJournalIsRejectedOverHttp() throws Exception {
        login("admin", "journal-http-admin-password");

        HttpResponse<String> formPage = get(baseUrl + "/journals/" + fixture.main().getId() + "/new");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("_csrf", csrf(formPage.body()));
        form.put("journalNumber", "200");
        form.put("entryDate", "2026-12-10");
        form.put("lines[0].accountNumber", "110");
        form.put("lines[0].debitAmount", "100.00");
        form.put("lines[1].accountNumber", "120");
        form.put("lines[1].creditAmount", "50.00");

        HttpResponse<String> response = postForm(baseUrl + "/journals/" + fixture.main().getId(), form);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("Total debits must equal total credits");
        assertThat(journalEntryRepository.findByGroupIdAndJournalNumber(fixture.main().getId(), 200L)).isEmpty();
    }

    @Test
    void groupIsolationEnforcedOverHttp() throws Exception {
        login("admin", "journal-http-admin-password");

        HttpResponse<String> formPage = get(baseUrl + "/journals/" + fixture.main().getId() + "/new");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("_csrf", csrf(formPage.body()));
        form.put("journalNumber", "300");
        form.put("entryDate", "2026-12-10");
        form.put("lines[0].accountNumber", "110");
        form.put("lines[0].debitAmount", "100.00");
        form.put("lines[1].accountNumber", "120");
        form.put("lines[1].creditAmount", "100.00");
        postForm(baseUrl + "/journals/" + fixture.main().getId(), form);

        HttpResponse<String> otherGroupList = get(baseUrl + "/journals/" + fixture.other().getId());
        assertThat(otherGroupList.body()).doesNotContain("300");

        HttpResponse<String> otherGroupDetails = get(baseUrl + "/journals/" + fixture.other().getId() + "/300");
        assertThat(otherGroupDetails.statusCode()).isEqualTo(404);
    }

    @Test
    void unauthorizedWriteIsDeniedOverHttp() throws Exception {
        HttpResponse<String> loginPage = get(baseUrl + "/login");
        Map<String, String> loginForm = new LinkedHashMap<>();
        loginForm.put("_csrf", csrf(loginPage.body()));
        loginForm.put("username", "admin");
        loginForm.put("password", "journal-http-admin-password");
        HttpResponse<String> login = postForm(baseUrl + "/login", loginForm);
        assertThat(login.statusCode()).isEqualTo(302);

        HttpResponse<String> list = get(baseUrl + "/journals/" + fixture.main().getId());
        assertThat(list.statusCode()).isEqualTo(200);

        HttpClient restrictedClient = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
        this.client = restrictedClient;
        HttpResponse<String> restrictedLoginPage = get(baseUrl + "/login");
        loginForm.put("_csrf", csrf(restrictedLoginPage.body()));
        loginForm.put("username", "readonly");
        loginForm.put("password", "readonly-password");
        HttpResponse<String> restrictedLogin = postForm(baseUrl + "/login", loginForm);
        assertThat(restrictedLogin.statusCode()).isEqualTo(302);

        assertThat(get(baseUrl + "/journals/" + fixture.main().getId()).statusCode()).isEqualTo(403);
        assertThat(get(baseUrl + "/journals/" + fixture.main().getId() + "/new").statusCode()).isEqualTo(403);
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

    private HttpResponse<String> postForm(String url, Map<String, String> form) throws Exception {
        String body = form.entrySet().stream().map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return send(request);
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String csrf(String html) {
        Matcher matcher = CSRF.matcher(html);
        assertThat(matcher.find()).as("CSRF token in rendered form").isTrue();
        return matcher.group(1);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
