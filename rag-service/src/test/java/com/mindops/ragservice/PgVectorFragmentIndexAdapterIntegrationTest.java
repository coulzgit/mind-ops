package com.mindops.ragservice;

import com.mindops.ragservice.application.model.IndexedFragment;
import com.mindops.ragservice.infrastructure.persistence.adapter.PgVectorFragmentIndexAdapter;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_PGVECTOR_URL", matches = ".+")
class PgVectorFragmentIndexAdapterIntegrationTest {
    @Test
    void retrievesProvenanceAndDoesNotDuplicateAReindexedVersion() {
        String url = System.getenv("MINDOPS_TEST_PGVECTOR_URL");
        assertThat(url).matches("jdbc:postgresql://(localhost|127\\.0\\.0\\.1):[0-9]+/[a-zA-Z0-9_]+");
        var datasource = new SingleConnectionDataSource(url,
                System.getenv("MINDOPS_TEST_PGVECTOR_USER"),
                System.getenv("MINDOPS_TEST_PGVECTOR_PASSWORD"), true);
        try {
            JdbcTemplate jdbc = new JdbcTemplate(datasource);
            jdbc.execute("CREATE TEMP TABLE rag_fragment_index "
                    + "(id text PRIMARY KEY, content text NOT NULL, source_id text NOT NULL, "
                    + "source_version text NOT NULL, source_date date, environment text NOT NULL, "
                    + "service text NOT NULL, roles text[] NOT NULL, sha256 text NOT NULL, "
                    + "start_code_point integer NOT NULL, end_code_point integer NOT NULL, "
                    + "ingested_at timestamptz NOT NULL, embedding vector(768))");
            var index = new PgVectorFragmentIndexAdapter(jdbc, 768);
            IndexedFragment fragment = indexedFragment();

            index.upsert(fragment);
            index.upsert(fragment);

            assertThat(jdbc.queryForObject(
                    "SELECT count(*) FROM rag_fragment_index WHERE id = ?", Integer.class, fragment.id()))
                    .isEqualTo(1);
            assertThat(index.findById(fragment.id())).hasValueSatisfying(found -> {
                assertThat(found.sourceId()).isEqualTo("runbook-md-01");
                assertThat(found.version()).isEqualTo("v1");
                assertThat(found.roles()).containsExactly("MINDOPS_VIEWER");
                assertThat(found.sourceDate()).isEqualTo(LocalDate.of(2026, 1, 1));
                assertThat(found.sha256()).isEqualTo("0".repeat(64));
                assertThat(found.embedding()).hasSize(768);
                assertThat(found.embedding()[0]).isEqualTo(1);
            });
        } finally {
            datasource.destroy();
        }
    }

    private static IndexedFragment indexedFragment() {
        float[] embedding = new float[768];
        embedding[0] = 1;
        return new IndexedFragment("runbook-md-01:v1:0", "Synthetic text",
                "runbook-md-01", "v1", LocalDate.of(2026, 1, 1),
                "poc", "rag-service", List.of("MINDOPS_VIEWER"),
                "0".repeat(64), 0, 14, Instant.parse("2026-01-01T00:00:00Z"), embedding);
    }
}
