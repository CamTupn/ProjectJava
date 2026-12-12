package com.scentstation.integration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

/** One disposable MySQL instance per test JVM. Never connects to a real database. */
public abstract class ContainerDatabaseSupport {
    private static final class Holder {
        static final MySQLContainer MYSQL = start();
    }

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        MySQLContainer mysql = Holder.MYSQL;
        registry.add("spring.datasource.url", () -> mysql.getJdbcUrl()
                + (mysql.getJdbcUrl().contains("?") ? "&" : "?")
                + "connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true");
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("app.kiosk.token-secret", () -> "integration-only-secret-not-for-deployment-2026");
    }

    private static MySQLContainer start() {
        Path temp = null;
        try {
            Path source = Path.of("..", "database", "schema.sql");
            if (!Files.isRegularFile(source)) source = Path.of("database", "schema.sql");
            String schema = Files.readString(source, StandardCharsets.UTF_8)
                    .replace("\uFEFF", "")
                    .replaceAll("(?im)^\\s*CREATE\\s+DATABASE\\s+IF\\s+NOT\\s+EXISTS\\s+`?scentstation`?\\b`?[^;]*;", "")
                    .replaceAll("(?im)^\\s*USE\\s+`?scentstation`?\\s*;", "");
            if (schema.matches("(?is).*\\b(?:CREATE|DROP|ALTER)\\s+(?:DATABASE|SCHEMA)\\b.*")
                    || schema.matches("(?is).*\\n\\s*USE\\s+[^;]+;.*")) {
                throw new IllegalStateException("Unexpected database-level SQL in schema.sql");
            }
            temp = Files.createTempFile("scentstation-test-schema-", ".sql");
            Files.writeString(temp, "USE scentstation_test;\n" + schema, StandardCharsets.UTF_8);
            MySQLContainer mysql = new MySQLContainer("mysql:8.4")
                    .withDatabaseName("scentstation_test")
                    .withUsername("scentstation_tester")
                    .withPassword(UUID.randomUUID().toString())
                    .withEnv("TZ", "UTC")
                    .withStartupTimeout(Duration.ofMinutes(3))
                    .withCopyFileToContainer(MountableFile.forHostPath(temp), "/docker-entrypoint-initdb.d/01-schema.sql")
                    .withCopyFileToContainer(MountableFile.forClasspathResource("integration-fixture.sql"), "/docker-entrypoint-initdb.d/02-fixture.sql");
            mysql.start();
            return mysql;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot prepare disposable test database", e);
        } finally {
            if (temp != null) {
                try { Files.deleteIfExists(temp); } catch (IOException ignored) { temp.toFile().deleteOnExit(); }
            }
        }
    }
}
