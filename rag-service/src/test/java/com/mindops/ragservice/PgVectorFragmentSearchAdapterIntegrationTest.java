package com.mindops.ragservice;

import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.infrastructure.persistence.adapter.PgVectorFragmentSearchAdapter;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_PGVECTOR_URL", matches = ".+")
class PgVectorFragmentSearchAdapterIntegrationTest {
    @Test
    void excludesStaleVersionsAndFragmentsOutsideCurrentAccess() {
        String url = System.getenv("MINDOPS_TEST_PGVECTOR_URL");
        assertThat(url).matches("jdbc:postgresql://(localhost|127\\.0\\.0\\.1):[0-9]+/[a-zA-Z0-9_]+");
        var datasource = new SingleConnectionDataSource(url, System.getenv("MINDOPS_TEST_PGVECTOR_USER"),
                System.getenv("MINDOPS_TEST_PGVECTOR_PASSWORD"), true);
        try {
            JdbcTemplate jdbc = new JdbcTemplate(datasource);
            createTemporaryIndex(jdbc);
            insert(jdbc, "allowed-v1", "stale version", "runbook", "v1", "poc", "rag-service",
                    new String[] {"MINDOPS_VIEWER"}, "1".repeat(64));
            insert(jdbc, "allowed-v2", "current authorized fragment", "runbook", "v2", "poc", "rag-service",
                    new String[] {"MINDOPS_VIEWER"}, "2".repeat(64));
            insert(jdbc, "private", "restricted fragment", "private", "v1", "poc", "rag-service",
                    new String[] {"MINDOPS_ADMIN"}, "3".repeat(64));
            insert(jdbc, "wrong-env", "wrong environment", "production", "v1", "prod", "rag-service",
                    new String[] {"MINDOPS_VIEWER"}, "4".repeat(64));

            var matches = new PgVectorFragmentSearchAdapter(jdbc).search(vector(),
                    new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_VIEWER")),
                    List.of(source("runbook", "v2", "2".repeat(64)),
                            source("private", "v1", "3".repeat(64)),
                            source("production", "v1", "4".repeat(64))), 5);

            assertThat(matches).extracting(match -> match.text())
                    .containsExactly("current authorized fragment");
        } finally {
            datasource.destroy();
        }
    }

    private static void createTemporaryIndex(JdbcTemplate jdbc) {
        jdbc.execute("""
                CREATE TEMP TABLE rag_fragment_index (
                    id text PRIMARY KEY, content text NOT NULL, source_id text NOT NULL,
                    source_version text NOT NULL, source_date date, environment text NOT NULL,
                    service text NOT NULL, roles text[] NOT NULL, sha256 text NOT NULL,
                    start_code_point integer NOT NULL, end_code_point integer NOT NULL,
                    ingested_at timestamptz NOT NULL, embedding vector(768) NOT NULL
                )
                """);
    }

    private static void insert(JdbcTemplate jdbc, String id, String content, String sourceId, String version,
                               String environment, String service, String[] roles, String hash) {
        jdbc.update("""
                INSERT INTO rag_fragment_index
                (id, content, source_id, source_version, source_date, environment, service,
                 roles, sha256, start_code_point, end_code_point, ingested_at, embedding)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 10, ?, CAST(? AS vector(768)))
                """, ps -> {
            ps.setString(1, id);
            ps.setString(2, content);
            ps.setString(3, sourceId);
            ps.setString(4, version);
            ps.setObject(5, LocalDate.of(2026, 1, 1));
            ps.setString(6, environment);
            ps.setString(7, service);
            ps.setArray(8, ps.getConnection().createArrayOf("text", roles));
            ps.setString(9, hash);
            ps.setTimestamp(10, Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));
            ps.setString(11, vectorLiteral());
        });
    }

    private static Source source(String id, String version, String hash) {
        return new Source(id, id + ".md", version, LocalDate.of(2026, 1, 1), "poc", "rag-service",
                Set.of("MINDOPS_VIEWER"), hash);
    }

    private static float[] vector() {
        float[] vector = new float[768];
        vector[0] = 1;
        return vector;
    }

    private static String vectorLiteral() {
        return "[1," + "0,".repeat(766) + "0]";
    }
}
