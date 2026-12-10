package com.mindops.ragservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.document.Document;
import org.springframework.ai.google.genai.embedding.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions.TaskType;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Isolated check that real Gemini 768-dimension vectors are stored and searched in the local
 * pgvector test database, using a temporary table and synthetic texts only.
 */
@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_GEMINI_PGVECTOR", matches = "true")
class GeminiPgvectorLiveIntegrationTest {
    private static final int DIMENSIONS = 768;
    private static final String TABLE = "mindops_gemini_vector_test";

    @Test
    void storesGeminiVectorsAndFindsTheRelevantFragmentWithItsMetadata() {
        var datasource = new SingleConnectionDataSource(
                url(), required("MINDOPS_TEST_PGVECTOR_USER"), required("MINDOPS_TEST_PGVECTOR_PASSWORD"), true);
        try {
            var jdbc = new JdbcTemplate(datasource);
            jdbc.execute("CREATE TEMP TABLE " + TABLE + " (id uuid PRIMARY KEY, content text, "
                    + "metadata json, embedding vector(" + DIMENSIONS + "))");
            var store = PgVectorStore.builder(jdbc, geminiEmbeddings())
                    .schemaName("pg_temp").vectorTableName(TABLE)
                    .dimensions(DIMENSIONS).initializeSchema(false).build();
            var restart = fragment("Synthetic runbook: restart the demo service after a timeout.", "runbook-demo");
            var backup = fragment("Synthetic note: the demo backup runs every night at two.", "note-backup");

            store.add(List.of(restart, backup));
            var found = store.similaritySearch(SearchRequest.builder()
                    .query("How do I recover the demo service after a timeout?").topK(1)
                    .similarityThresholdAll().build());

            Integer storedDimensions = jdbc.queryForObject(
                    "SELECT vector_dims(embedding) FROM " + TABLE + " WHERE id = ?::uuid", Integer.class, restart.getId());
            System.out.println("Gemini pgvector storedDimensions=" + storedDimensions);
            assertThat(storedDimensions).isEqualTo(DIMENSIONS);
            assertThat(found).extracting(Document::getId).containsExactly(restart.getId());
            assertThat(found.get(0).getMetadata())
                    .containsEntry("sourceId", "runbook-demo").containsEntry("version", "v1")
                    .containsEntry("roles", "MINDOPS_VIEWER");
        } finally {
            datasource.destroy();
        }
    }

    private static Document fragment(String text, String sourceId) {
        return new Document(UUID.randomUUID().toString(), text,
                Map.of("sourceId", sourceId, "version", "v1", "roles", "MINDOPS_VIEWER"));
    }

    private static GoogleGenAiTextEmbeddingModel geminiEmbeddings() {
        var connection = GoogleGenAiEmbeddingConnectionDetails.builder().apiKey(required("GEMINI_API_KEY")).build();
        var options = GoogleGenAiTextEmbeddingOptions.builder().model("gemini-embedding-001")
                .dimensions(DIMENSIONS).taskType(TaskType.RETRIEVAL_DOCUMENT).build();
        return new GoogleGenAiTextEmbeddingModel(connection, options);
    }

    private static String url() {
        String url = required("MINDOPS_TEST_PGVECTOR_URL");
        assertThat(url).matches("jdbc:postgresql://(localhost|127\\.0\\.0\\.1):[0-9]+/[a-zA-Z0-9_]+");
        return url;
    }

    private static String required(String name) {
        String value = System.getenv(name);
        assertThat(value).as(name).isNotBlank();
        return value;
    }
}
