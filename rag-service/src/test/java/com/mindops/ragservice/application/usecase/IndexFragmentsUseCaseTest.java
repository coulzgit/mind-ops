package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.exception.IndexException;
import com.mindops.ragservice.application.model.Fragment;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.FragmentIndexPort;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IndexFragmentsUseCaseTest {
    private static final Source SOURCE = new Source("runbook-md-01", "runbook-synthetique.md",
            "v1", LocalDate.of(2026, 1, 1), "poc", "rag-service",
            Set.of("MINDOPS_VIEWER"), "0".repeat(64));

    @Test
    void indexesAFragmentWithProvenance() {
        EmbeddingPort embeddings = mock(EmbeddingPort.class);
        FragmentIndexPort index = mock(FragmentIndexPort.class);
        when(embeddings.embed("synthetic text")).thenReturn(new float[]{1, 0, 0});
        Fragment fragment = new Fragment("runbook-md-01:v1:0", "synthetic text", SOURCE,
                0, 14, Instant.parse("2026-01-01T00:00:00Z"));

        new IndexFragmentsUseCase(embeddings, index).index(List.of(fragment));

        verify(index).upsert(org.mockito.ArgumentMatchers.argThat(indexed ->
                indexed.id().equals(fragment.id())
                        && indexed.sourceId().equals(SOURCE.id())
                        && indexed.version().equals(SOURCE.version())
                        && indexed.roles().equals(List.of("MINDOPS_VIEWER"))
                        && indexed.startCodePoint() == 0
                        && indexed.endCodePoint() == 14));
    }

    @Test
    void exposesEmbeddingAndStorageFailuresWithoutProviderDetails() {
        EmbeddingPort failingEmbedding = mock(EmbeddingPort.class);
        when(failingEmbedding.embed(any())).thenThrow(new IllegalStateException("provider-secret"));
        assertThatThrownBy(() -> new IndexFragmentsUseCase(failingEmbedding, mock(FragmentIndexPort.class))
                .index(List.of(fragment())))
                .isInstanceOf(IndexException.class)
                .hasMessage("Fragment index rejected: EMBEDDING_FAILED")
                .hasMessageNotContaining("provider-secret");

        EmbeddingPort embeddings = mock(EmbeddingPort.class);
        when(embeddings.embed(any())).thenReturn(new float[]{1, 0, 0});
        FragmentIndexPort failingIndex = mock(FragmentIndexPort.class);
        org.mockito.Mockito.doThrow(new IllegalStateException("database-secret"))
                .when(failingIndex).upsert(any());
        assertThatThrownBy(() -> new IndexFragmentsUseCase(embeddings, failingIndex).index(List.of(fragment())))
                .isInstanceOf(IndexException.class)
                .hasMessage("Fragment index rejected: STORAGE_FAILED")
                .hasMessageNotContaining("database-secret");
    }

    private static Fragment fragment() {
        return new Fragment("runbook-md-01:v1:0", "synthetic text", SOURCE,
                0, 14, Instant.parse("2026-01-01T00:00:00Z"));
    }
}
