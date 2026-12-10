package com.mindops.ragservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.google.genai.embedding.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions.TaskType;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Isolated real Gemini embedding call with a synthetic text only; disabled unless explicitly enabled.
 */
@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_GEMINI_EMBEDDING", matches = "true")
class GeminiEmbeddingLiveIntegrationTest {
    private static final String MODEL = "gemini-embedding-001";
    private static final int REQUESTED_DIMENSIONS = 768;
    private static final String SYNTHETIC_TEXT = "Synthetic runbook: restart the demo service after a timeout.";

    @Test
    void returnsEmbeddingWithRequestedDimensions() {
        String apiKey = System.getenv("GEMINI_API_KEY");
        assertThat(apiKey).as("GEMINI_API_KEY").isNotBlank();
        var connection = GoogleGenAiEmbeddingConnectionDetails.builder().apiKey(apiKey).build();
        var options = GoogleGenAiTextEmbeddingOptions.builder()
                .model(MODEL).dimensions(REQUESTED_DIMENSIONS).taskType(TaskType.RETRIEVAL_DOCUMENT).build();
        var model = new GoogleGenAiTextEmbeddingModel(connection, options);

        float[] embedding = model.embed(SYNTHETIC_TEXT);

        System.out.println("Gemini embedding model=" + MODEL + " effectiveDimensions=" + embedding.length);
        assertThat(embedding).hasSize(REQUESTED_DIMENSIONS);
    }
}
