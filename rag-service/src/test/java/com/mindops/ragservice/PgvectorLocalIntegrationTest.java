package com.mindops.ragservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_PGVECTOR_URL", matches = ".+")
class PgvectorLocalIntegrationTest {
    @Test
    void storesAndFindsSyntheticDocumentInTemporaryTable() {
        String url = System.getenv("MINDOPS_TEST_PGVECTOR_URL");
        assertThat(url).matches("jdbc:postgresql://(localhost|127\\.0\\.0\\.1):[0-9]+/[a-zA-Z0-9_]+");
        assertThat(System.getenv("MINDOPS_TEST_PGVECTOR_USER")).isNotBlank();
        assertThat(System.getenv("MINDOPS_TEST_PGVECTOR_PASSWORD")).isNotBlank();
        var datasource = new SingleConnectionDataSource(
                url,
                System.getenv("MINDOPS_TEST_PGVECTOR_USER"),
                System.getenv("MINDOPS_TEST_PGVECTOR_PASSWORD"), true);
        try {
            var jdbc = new JdbcTemplate(datasource);
            jdbc.execute("CREATE TEMP TABLE mindops_vector_test "
                    + "(id uuid PRIMARY KEY, content text, metadata json, embedding vector(3))");
            EmbeddingModel embeddings = mock(EmbeddingModel.class);
            when(embeddings.embed(anyList(), any(), any())).thenReturn(List.of(new float[]{1, 0, 0}));
            when(embeddings.embed("synthetic query")).thenReturn(new float[]{1, 0, 0});
            var store = PgVectorStore.builder(jdbc, embeddings)
                    .schemaName("pg_temp").vectorTableName("mindops_vector_test")
                    .dimensions(3).initializeSchema(false).build();
            var document = new Document(UUID.randomUUID().toString(), "Synthetic runbook", Map.of());

            store.add(List.of(document));
            var found = store.similaritySearch(SearchRequest.builder()
                    .query("synthetic query").topK(1).similarityThresholdAll().build());
            assertThat(found).extracting(Document::getId).containsExactly(document.getId());
        } finally {
            datasource.destroy();
        }
    }
}
