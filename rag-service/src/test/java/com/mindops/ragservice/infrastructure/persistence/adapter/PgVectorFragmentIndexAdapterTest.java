package com.mindops.ragservice.infrastructure.persistence.adapter;

import com.mindops.ragservice.application.exception.IndexException;
import com.mindops.ragservice.application.model.IndexedFragment;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class PgVectorFragmentIndexAdapterTest {
    @Test
    void translatesStorageFailureWithoutExposingDatabaseDetails() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        doThrow(new IllegalStateException("database-secret-detail"))
                .when(jdbc).update(anyString(), any(org.springframework.jdbc.core.PreparedStatementSetter.class));

        var adapter = new PgVectorFragmentIndexAdapter(jdbc, 768);

        assertThatThrownBy(() -> adapter.upsert(fragment()))
                .isInstanceOf(IndexException.class)
                .hasMessage("Fragment index rejected: STORAGE_FAILED")
                .hasMessageNotContaining("database-secret-detail");
    }

    @Test
    void rejectsUnapprovedVectorDimensions() {
        assertThatThrownBy(() -> new PgVectorFragmentIndexAdapter(mock(JdbcTemplate.class), 3))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The approved Gemini embedding dimension is 768");
    }

    private static IndexedFragment fragment() {
        float[] embedding = new float[768];
        embedding[0] = 1;
        return new IndexedFragment("source:v1:0", "synthetic text", "source", "v1",
                LocalDate.of(2026, 1, 1), "poc", "rag-service", List.of("MINDOPS_VIEWER"),
                "0".repeat(64), 0, 14, Instant.parse("2026-01-01T00:00:00Z"), embedding);
    }
}
