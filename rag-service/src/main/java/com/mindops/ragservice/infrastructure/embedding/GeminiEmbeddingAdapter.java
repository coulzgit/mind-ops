package com.mindops.ragservice.infrastructure.embedding;

import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.exception.IndexException;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;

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
}
