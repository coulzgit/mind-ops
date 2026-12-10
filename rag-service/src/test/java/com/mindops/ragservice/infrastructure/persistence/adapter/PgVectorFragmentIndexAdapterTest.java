package com.mindops.ragservice.infrastructure.persistence.adapter;

import com.mindops.ragservice.application.exception.IndexException;
import com.mindops.ragservice.application.model.IndexedFragment;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

    @Test
    void mapsTheStoredEmbeddingWhenFindingAFragment() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        ResultSet rs = mock(ResultSet.class);
        Array roles = mock(Array.class);
        float[] embedding = new float[768];
        embedding[0] = 1.25f;
        when(rs.next()).thenReturn(true);
        when(rs.getArray("roles")).thenReturn(roles);
        when(roles.getArray()).thenReturn(new String[] {"MINDOPS_VIEWER"});
        when(rs.getString("id")).thenReturn("source:v1:0");
        when(rs.getString("content")).thenReturn("synthetic text");
        when(rs.getString("source_id")).thenReturn("source");
        when(rs.getString("source_version")).thenReturn("v1");
        when(rs.getString("environment")).thenReturn("poc");
        when(rs.getString("service")).thenReturn("rag-service");
        when(rs.getString("sha256")).thenReturn("0".repeat(64));
        when(rs.getString("embedding")).thenReturn(Arrays.toString(embedding));
        when(rs.getInt("start_code_point")).thenReturn(0);
        when(rs.getInt("end_code_point")).thenReturn(14);
        when(rs.getTimestamp("ingested_at")).thenReturn(Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));
        when(jdbc.query(anyString(), any(ResultSetExtractor.class), any(Object[].class)))
                .thenAnswer(invocation -> {
                    ResultSetExtractor<?> extractor = invocation.getArgument(1);
                    return extractor.extractData(rs);
                });

        Optional<IndexedFragment> found = new PgVectorFragmentIndexAdapter(jdbc, 768).findById("source:v1:0");

        assertThat(found).hasValueSatisfying(fragment -> {
            assertThat(fragment.embedding()).hasSize(768);
            assertThat(fragment.embedding()[0]).isEqualTo(1.25f);
            assertThat(fragment.embedding()[767]).isZero();
        });
    }

    private static IndexedFragment fragment() {
        float[] embedding = new float[768];
        embedding[0] = 1;
        return new IndexedFragment("source:v1:0", "synthetic text", "source", "v1",
                LocalDate.of(2026, 1, 1), "poc", "rag-service", List.of("MINDOPS_VIEWER"),
                "0".repeat(64), 0, 14, Instant.parse("2026-01-01T00:00:00Z"), embedding);
    }
}
