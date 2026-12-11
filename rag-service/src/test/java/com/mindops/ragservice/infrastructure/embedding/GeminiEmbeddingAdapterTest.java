package com.mindops.ragservice.infrastructure.embedding;

import com.mindops.ragservice.application.exception.IndexException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.mockito.ArgumentCaptor;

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

    @Test
    void requestsGeminiRetrievalQueryEmbeddings() {
        GoogleGenAiTextEmbeddingModel model = mock(GoogleGenAiTextEmbeddingModel.class);
        float[] vector = {0.25f, 0.75f};
        when(model.call(org.mockito.ArgumentMatchers.any(EmbeddingRequest.class)))
                .thenReturn(new EmbeddingResponse(List.of(new Embedding(vector, 0))));

        assertThat(new GeminiEmbeddingAdapter(model).embedQuery("synthetic question"))
                .containsExactly(vector);
        ArgumentCaptor<EmbeddingRequest> request = ArgumentCaptor.forClass(EmbeddingRequest.class);
        org.mockito.Mockito.verify(model).call(request.capture());
        assertThat(request.getValue().getInstructions()).containsExactly("synthetic question");
        assertThat(request.getValue().getOptions())
                .isInstanceOf(GoogleGenAiTextEmbeddingOptions.class)
                .extracting(options -> ((GoogleGenAiTextEmbeddingOptions) options).getTaskType())
                .isEqualTo(GoogleGenAiTextEmbeddingOptions.TaskType.RETRIEVAL_QUERY);
    }
}
