package com.mindops.ragservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_PGVECTOR_COMPOSE", matches = "true")
class PgvectorComposeIntegrationTest {

    @Test
    void testRoleHasOnlyRequiredDatabasePrivilegesAndCanSeeVectorExtension() throws SQLException {
        try (Connection connection = openConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("""
                     SELECT current_database(), current_user, r.rolsuper, r.rolcreatedb, r.rolcreaterole,
                            has_database_privilege(current_user, current_database(), 'CONNECT'),
                            has_database_privilege(current_user, current_database(), 'TEMPORARY'),
                            has_database_privilege(current_user, current_database(), 'CREATE'),
                            has_schema_privilege(current_user, 'public', 'CREATE'),
                            (SELECT extversion FROM pg_extension WHERE extname = 'vector')
                     FROM pg_roles r WHERE r.rolname = current_user
                     """)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).isEqualTo("mindops_vector_test");
            assertThat(result.getString(2)).isEqualTo(System.getenv("MINDOPS_TEST_PGVECTOR_USER"));
            assertThat(result.getBoolean(3)).isFalse();
            assertThat(result.getBoolean(4)).isFalse();
            assertThat(result.getBoolean(5)).isFalse();
            assertThat(result.getBoolean(6)).isTrue();
            assertThat(result.getBoolean(7)).isTrue();
            assertThat(result.getBoolean(8)).isFalse();
            assertThat(result.getBoolean(9)).isFalse();
            assertThat(result.getString(10)).isEqualTo("0.8.1");
            assertThat(result.next()).isFalse();
        }
    }

    @Test
    void rejectsIncorrectPassword() {
        String url = validatedUrl();
        String user = requiredEnvironment("MINDOPS_TEST_PGVECTOR_USER");
        String wrongPassword = requiredEnvironment("MINDOPS_TEST_PGVECTOR_PASSWORD") + "-incorrect";

        assertThatExceptionOfType(SQLException.class)
                .isThrownBy(() -> DriverManager.getConnection(url, user, wrongPassword))
                .satisfies(error -> assertThat(error.getSQLState()).isEqualTo("28P01"));
    }

    @Test
    void temporaryVectorTableDoesNotOutliveConnection() throws SQLException {
        try (Connection connection = openConnection();
             var statement = connection.createStatement()) {
            statement.execute("CREATE TEMP TABLE mindops_compose_test (embedding vector(3))");
            statement.execute("INSERT INTO mindops_compose_test VALUES ('[1,2,3]')");
            try (var result = statement.executeQuery("SELECT count(*) FROM mindops_compose_test")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getInt(1)).isEqualTo(1);
            }
        }
        try (Connection connection = openConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT to_regclass('pg_temp.mindops_compose_test')")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).isNull();
        }
    }

    private static Connection openConnection() throws SQLException {
        return DriverManager.getConnection(validatedUrl(), requiredEnvironment("MINDOPS_TEST_PGVECTOR_USER"),
                requiredEnvironment("MINDOPS_TEST_PGVECTOR_PASSWORD"));
    }

    private static String validatedUrl() {
        String url = requiredEnvironment("MINDOPS_TEST_PGVECTOR_URL");
        assertThat(url).matches("jdbc:postgresql://(localhost|127\\.0\\.0\\.1):[0-9]+/mindops_vector_test");
        return url;
    }

    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        assertThat(value).as(name).isNotBlank();
        return value;
    }
}
