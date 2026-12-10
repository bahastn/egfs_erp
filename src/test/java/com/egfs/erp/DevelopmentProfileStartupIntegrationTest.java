package com.egfs.erp;

import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class DevelopmentProfileStartupIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_test_dev");
    }

    @Autowired
    private ApplicationContext applicationContext;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private Flyway flyway;

    @Test
    void developmentStartsWithStandardRoleAndAllMigrations() throws Exception {
        assertThat(applicationContext).isNotNull();
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getUserName()).isEqualTo("egfs_erp");
            assertThat(connection.getCatalog()).isEqualTo("egfs_test_dev");
        }
        assertThat(flyway.info().applied()).hasSize(6);
    }
}
