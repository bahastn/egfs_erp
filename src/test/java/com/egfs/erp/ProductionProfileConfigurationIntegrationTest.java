package com.egfs.erp;

import com.egfs.erp.testsupport.EmbeddedPostgresTestManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("prod")
class ProductionProfileConfigurationIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        EmbeddedPostgresTestManager.register(registry, "egfs_test_prod");
    }

    @Autowired
    private DataSource dataSource;
    @Autowired
    private Environment environment;
    @Autowired
    private Flyway flyway;

    @Test
    void productionResolvesStandardRoleAndValidatesConfiguration() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getUserName()).isEqualTo("egfs_erp");
            assertThat(connection.getCatalog()).isEqualTo("egfs_test_prod");
        }
        assertThat(environment.getProperty("spring.thymeleaf.cache", Boolean.class)).isTrue();
        assertThat(flyway.info().applied()).hasSize(6);
    }
}
