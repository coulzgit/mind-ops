package com.mindops.ragservice.infrastructure.embedding;

import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.exception.IndexException;
import java.util.List;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;

public final class GeminiEmbeddingAdapter implements EmbeddingPort {
    private final GoogleGenAiTextEmbeddingModel model;

    public GeminiEmbeddingAdapter(GoogleGenAiTextEmbeddingModel model) {
        this.model = java.util.Objects.requireNonNull(model);
    }

    @Override
    public float[] embed(String text) {
        try {
            return model.embed(text);
        } catch (RuntimeException e) {
            throw new IndexException(IndexException.Reason.EMBEDDING_FAILED);
        }
    }

    @Override
    public float[] embedQuery(String text) {
        try {
            var options = GoogleGenAiTextEmbeddingOptions.builder()
                    .taskType(GoogleGenAiTextEmbeddingOptions.TaskType.RETRIEVAL_QUERY)
                    .build();
            return model.call(new EmbeddingRequest(List.of(text), options)).getResult().getOutput();
        } catch (RuntimeException e) {
            throw new IndexException(IndexException.Reason.EMBEDDING_FAILED);
        }
    }
}
