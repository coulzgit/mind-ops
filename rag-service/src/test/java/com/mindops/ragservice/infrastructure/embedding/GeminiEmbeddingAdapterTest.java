package com.mindops.ragservice.infrastructure.embedding;

import com.mindops.ragservice.application.exception.IndexException;
import org.junit.jupiter.api.Test;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeminiEmbeddingAdapterTest {
    @Test
    void delegatesSyntheticTextToTheEmbeddingModel() {
        GoogleGenAiTextEmbeddingModel model = mock(GoogleGenAiTextEmbeddingModel.class);
        when(model.embed("synthetic fragment")).thenReturn(new float[]{0.25f, 0.75f});

        assertThat(new GeminiEmbeddingAdapter(model).embed("synthetic fragment"))
                .containsExactly(0.25f, 0.75f);
    }

    @Test
    void hidesProviderDetailsWhenEmbeddingFails() {
        GoogleGenAiTextEmbeddingModel model = mock(GoogleGenAiTextEmbeddingModel.class);
        when(model.embed("synthetic fragment"))
                .thenThrow(new IllegalStateException("provider-secret-detail"));

        assertThatThrownBy(() -> new GeminiEmbeddingAdapter(model).embed("synthetic fragment"))
                .isInstanceOf(IndexException.class)
                .hasMessage("Fragment index rejected: EMBEDDING_FAILED")
                .hasMessageNotContaining("provider-secret-detail");
    }
}
