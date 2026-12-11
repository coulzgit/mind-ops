package com.mindops.ragservice.evaluation;

import com.google.genai.Client;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.TextGenerationPort;
import com.mindops.ragservice.infrastructure.embedding.GeminiEmbeddingAdapter;
import com.mindops.ragservice.infrastructure.generation.GeminiTextGenerationAdapter;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.google.genai.embedding.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;

final class RagEvaluationLiveModels {
    static final int DIMENSIONS = 768;
    static final String CHAT_MODEL = "gemini-flash-latest";
    static final String EMBEDDING_MODEL = "gemini-embedding-001";
    static final Map<String, String> VERSIONS = Map.of("embedding", EMBEDDING_MODEL + "/768",
            "generation", CHAT_MODEL + " (resolved version not reported)");
    static final Map<String, String> PARAMETERS = Map.of("topK", "5", "chunkSizeCodePoints", "1000",
            "embeddingTaskDocument", "RETRIEVAL_DOCUMENT", "embeddingTaskQuery", "RETRIEVAL_QUERY",
            "generationTemperature", "0.2", "generationMaxOutputTokens", "2048",
            "generationCandidateCount", "1");

    private RagEvaluationLiveModels() {}

    static EmbeddingPort embeddings() {
        var connection = GoogleGenAiEmbeddingConnectionDetails.builder()
                .apiKey(required("GEMINI_API_KEY")).build();
        var options = GoogleGenAiTextEmbeddingOptions.builder().model(EMBEDDING_MODEL)
                .dimensions(DIMENSIONS)
                .taskType(GoogleGenAiTextEmbeddingOptions.TaskType.RETRIEVAL_DOCUMENT).build();
        return new GeminiEmbeddingAdapter(new GoogleGenAiTextEmbeddingModel(connection, options));
    }

    static TextGenerationPort generation() {
        var options = GoogleGenAiChatOptions.builder().model(CHAT_MODEL).temperature(0.2)
                .maxOutputTokens(2048).candidateCount(1).build();
        var model = GoogleGenAiChatModel.builder()
                .genAiClient(Client.builder().apiKey(required("GEMINI_API_KEY")).build())
                .options(options).build();
        return new GeminiTextGenerationAdapter(model);
    }

    private static String required(String name) {
        String value = System.getenv(name);
        Assertions.assertThat(value).as(name).isNotBlank();
        return value;
    }
}
