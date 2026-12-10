package com.egfs.erp.testsupport;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.test.context.DynamicPropertyRegistry;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class EmbeddedPostgresTestManager {

    private static final String DATABASE_USERNAME = "egfs_erp";
    private static final String DATABASE_PASSWORD = "egfs_test_password";
    private static final Set<String> CREATED_DATABASES = new HashSet<>();
    private static final EmbeddedPostgres POSTGRES = start();

    private EmbeddedPostgresTestManager() {
    }

    public static synchronized void register(DynamicPropertyRegistry registry, String databaseName) {
        createDatabase(databaseName);
        registry.add("spring.datasource.url", () -> jdbcUrl(databaseName));
        registry.add("spring.datasource.username", () -> DATABASE_USERNAME);
        registry.add("spring.datasource.password", () -> DATABASE_PASSWORD);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.flyway.enabled", () -> true);
    }

    private static String jdbcUrl(String databaseName) {
        return POSTGRES.getJdbcUrl("postgres", databaseName)
                .replace("?user=postgres", "")
                .replace("&user=postgres", "");
    }

    private static void createDatabase(String databaseName) {
        if (!databaseName.matches("[a-z][a-z0-9_]+") || CREATED_DATABASES.contains(databaseName)) {
            return;
        }
        try (Connection connection = POSTGRES.getPostgresDatabase().getConnection();
             Statement statement = connection.createStatement()) {
            try (ResultSet role = statement.executeQuery(
                    "SELECT 1 FROM pg_roles WHERE rolname = '" + DATABASE_USERNAME + "'")) {
                if (role.next()) {
                    statement.execute("ALTER ROLE " + DATABASE_USERNAME + " WITH LOGIN PASSWORD '" + DATABASE_PASSWORD + "'");
                } else {
                    statement.execute("CREATE ROLE " + DATABASE_USERNAME + " LOGIN PASSWORD '" + DATABASE_PASSWORD + "'");
                }
            }
            try (ResultSet result = statement.executeQuery(
                    "SELECT 1 FROM pg_database WHERE datname = '" + databaseName + "'")) {
                if (!result.next()) {
                    statement.execute("CREATE DATABASE " + databaseName + " OWNER " + DATABASE_USERNAME);
                }
            }
            CREATED_DATABASES.add(databaseName);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not create isolated test database " + databaseName, exception);
        }
    }

    private static EmbeddedPostgres start() {
        Path target = Path.of("target").toAbsolutePath();
        try {
            return EmbeddedPostgres.builder()
                    .setOverrideWorkingDirectory(target.resolve("postgres-binaries").toFile())
                    .setDataDirectory(target.resolve("postgres-data").resolve(UUID.randomUUID().toString()))
                    .setPGStartupWait(Duration.ofSeconds(60))
                    .start();
        } catch (Exception exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}
