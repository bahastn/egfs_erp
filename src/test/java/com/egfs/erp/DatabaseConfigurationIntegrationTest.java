package com.egfs.erp;

import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DatabaseConfigurationIntegrationTest {

    private static final String JDBC_URL = "${EGFS_DB_URL:jdbc:postgresql://localhost:5432/egfs_erp}";
    private static final String USERNAME = "${EGFS_DB_USERNAME:egfs_erp}";
    private static final String PASSWORD = "${EGFS_DB_PASSWORD:egfserp@2026}";

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_test_provisioning");
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private Flyway flyway;

    @Test
    void runtimeProfilesResolveToStandardPostgreSqlDefaults() throws Exception {
        for (String profile : List.of("application.yml", "application-dev.yml", "application-test.yml")) {
            PropertySource<?> properties = new YamlPropertySourceLoader()
                    .load(profile, new ClassPathResource(profile)).getFirst();
            assertThat(properties.getProperty("spring.datasource.url")).isEqualTo(JDBC_URL);
            assertThat(properties.getProperty("spring.datasource.username")).isEqualTo(USERNAME);
            assertThat(properties.getProperty("spring.datasource.password")).isEqualTo(PASSWORD);
            assertThat(properties.getProperty("spring.datasource.driver-class-name"))
                    .isEqualTo("org.postgresql.Driver");
        }
        PropertySource<?> production = new YamlPropertySourceLoader()
                .load("prod", new ClassPathResource("application-prod.yml")).getFirst();
        assertThat(production.getProperty("spring.datasource.url")).isNull();
        assertThat(production.getProperty("spring.datasource.username")).isNull();
        assertThat(production.getProperty("spring.datasource.password")).isNull();
    }

    @Test
    void isolatedDatabaseUsesStandardRoleAndSupportsRepeatProvisioning() {
        EmbeddedPostgresTestManager.register((name, supplier) -> { }, "egfs_test_provisioning");

        String owner = jdbcTemplate.queryForObject(
                "SELECT pg_get_userbyid(datdba) FROM pg_database WHERE datname = current_database()", String.class);
        String currentUser = jdbcTemplate.queryForObject("SELECT current_user", String.class);
        Boolean canCreate = jdbcTemplate.queryForObject(
                "SELECT has_database_privilege(current_user, current_database(), 'CREATE')", Boolean.class);
        Boolean canLogin = jdbcTemplate.queryForObject(
                "SELECT rolcanlogin FROM pg_roles WHERE rolname = 'egfs_erp'", Boolean.class);

        assertThat(owner).isEqualTo("egfs_erp");
        assertThat(currentUser).isEqualTo("egfs_erp");
        assertThat(canCreate).isTrue();
        assertThat(canLogin).isTrue();
        assertThat(jdbcTemplate.queryForObject("SELECT current_database()", String.class))
                .isEqualTo("egfs_test_provisioning");
        assertThat(flyway.info().applied()).hasSize(6);
    }
}
