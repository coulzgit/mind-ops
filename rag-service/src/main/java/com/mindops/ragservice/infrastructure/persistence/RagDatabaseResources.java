package com.mindops.ragservice.infrastructure.persistence;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import java.util.Objects;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;

public final class RagDatabaseResources implements AutoCloseable {
    private static final String MIGRATION_LOCATION = "classpath:db/rag-migration";

    private final HikariDataSource applicationDataSource;
    private final HikariDataSource migrationDataSource;
    private final JdbcTemplate jdbcTemplate;

    public RagDatabaseResources(String url, String primaryDatabaseUrl, String applicationUser,
            String applicationPassword, String migrationUser, String migrationPassword) {
        requirePostgresUrl(url);
        requireSeparateDatabase(url, primaryDatabaseUrl);
        requireCredentials(applicationUser, applicationPassword);
        requireCredentials(migrationUser, migrationPassword);
        requireDistinctRoles(applicationUser, migrationUser);
        HikariDataSource application = createDataSource("mindops-rag", url, applicationUser, applicationPassword);
        HikariDataSource migration = createDataSource("mindops-rag-flyway", url, migrationUser, migrationPassword);
        try {
            Flyway.configure()
                    .dataSource(migration)
                    .locations(MIGRATION_LOCATION)
                    .load()
                    .migrate();
        } catch (RuntimeException e) {
            migration.close();
            application.close();
            throw e;
        }
        this.applicationDataSource = application;
        this.migrationDataSource = migration;
        this.jdbcTemplate = new JdbcTemplate(application);
    }

    public JdbcTemplate jdbcTemplate() {
        return jdbcTemplate;
    }

    @Override
    public void close() {
        migrationDataSource.close();
        applicationDataSource.close();
    }

    private static HikariDataSource createDataSource(String poolName, String url, String username, String password) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(poolName);
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(0);
        return new HikariDataSource(config);
    }

    private static void requirePostgresUrl(String url) {
        if (url == null || !url.startsWith("jdbc:postgresql://")) {
            throw new IllegalArgumentException("RAG database URL must target PostgreSQL");
        }
    }

    private static void requireCredentials(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("RAG database credentials must be configured");
        }
    }

    private static void requireSeparateDatabase(String ragUrl, String primaryUrl) {
        if (primaryUrl == null || primaryUrl.isBlank()) {
            throw new IllegalArgumentException("Primary database URL must be configured");
        }
        URI rag = URI.create(ragUrl.substring("jdbc:".length()));
        URI primary = URI.create(primaryUrl.substring("jdbc:".length()));
        if (rag.getHost() != null && primary.getHost() != null
                && rag.getHost().equalsIgnoreCase(primary.getHost())
                && effectivePort(rag) == effectivePort(primary)
                && Objects.equals(rag.getPath(), primary.getPath())) {
            throw new IllegalArgumentException("RAG database must be separate from the primary database");
        }
    }

    private static void requireDistinctRoles(String applicationUser, String migrationUser) {
        if (applicationUser.equalsIgnoreCase(migrationUser)) {
            throw new IllegalArgumentException("RAG application and migration roles must be distinct");
        }
    }

    private static int effectivePort(URI uri) {
        return uri.getPort() < 0 ? 5432 : uri.getPort();
    }
}
