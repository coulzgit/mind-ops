package com.mindops.ragservice.infrastructure.persistence.adapter;

import com.mindops.ragservice.application.exception.SearchException;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PgVectorFragmentSearchAdapterTest {
    private static final VerifiedIdentity VIEWER =
            new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_VIEWER"));

    @Test
    void filtersTrustedSourcesAndAclBeforeRankingAndLimit() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        ResultSet rs = resultSet();
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        Array sqlArray = mock(Array.class);
        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arrays = ArgumentCaptor.forClass(Object[].class);
        when(statement.getConnection()).thenReturn(connection);
        when(connection.createArrayOf(anyString(), any())).thenReturn(sqlArray);
        when(jdbc.query(sqlCaptor.capture(), any(PreparedStatementSetter.class), any(ResultSetExtractor.class)))
                .thenAnswer(invocation -> {
                    PreparedStatementSetter binder = invocation.getArgument(1);
                    binder.setValues(statement);
                    ResultSetExtractor<?> extractor = invocation.getArgument(2);
                    return extractor.extractData(rs);
                });

        var matches = new PgVectorFragmentSearchAdapter(jdbc)
                .search(vector(), VIEWER, List.of(source()), 3);
        String sql = sqlCaptor.getValue();

        assertThat(matches).singleElement().satisfies(match -> {
            assertThat(match.sourceId()).isEqualTo("runbook-md-01");
            assertThat(match.sourceVersion()).isEqualTo("v1");
            assertThat(match.startCodePoint()).isZero();
            assertThat(match.endCodePoint()).isEqualTo(15);
            assertThat(match.similarity()).isEqualTo(0.9);
        });
        assertThat(sql.indexOf("WHERE")).isLessThan(sql.indexOf("ORDER BY"));
        assertThat(sql.indexOf("ORDER BY")).isLessThan(sql.indexOf("LIMIT"));
        assertThat(sql).contains("FROM unnest", "authorized.source_id = indexed.source_id",
                "environment = ?", "service = ?", "roles &&");
        verify(connection, times(4)).createArrayOf(eq("text"), arrays.capture());
        var boundArrays = arrays.getAllValues();
        assertThat(boundArrays.get(0)).containsExactly("runbook-md-01");
        assertThat(boundArrays.get(1)).containsExactly("v1");
        assertThat(boundArrays.get(2)).containsExactly("0".repeat(64));
        assertThat(boundArrays.get(3)).containsExactly("MINDOPS_VIEWER");
        verify(statement).setString(5, "poc");
        verify(statement).setString(6, "rag-service");
        verify(statement).setInt(9, 3);
    }

    @Test
    void rejectsInvalidQueryVectorsAndHidesDatabaseFailures() {
        var adapter = new PgVectorFragmentSearchAdapter(mock(JdbcTemplate.class));
        assertThatThrownBy(() -> adapter.search(new float[768], VIEWER, List.of(source()), 2))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: INVALID_VECTOR");
        assertThatThrownBy(() -> adapter.search(vector(), VIEWER, List.of(source()), 6))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: INVALID_QUERY");

        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(anyString(), any(PreparedStatementSetter.class), any(ResultSetExtractor.class)))
                .thenThrow(new IllegalStateException("database-secret-detail"));
        assertThatThrownBy(() -> new PgVectorFragmentSearchAdapter(jdbc)
                .search(vector(), VIEWER, List.of(source()), 2))
                .isInstanceOf(SearchException.class)
                .hasMessage("Fragment search rejected: STORAGE_FAILED")
                .hasMessageNotContaining("database-secret-detail");
    }

    private static ResultSet resultSet() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true, false);
        when(rs.getString("id")).thenReturn("runbook-md-01:v1:0");
        when(rs.getString("content")).thenReturn("synthetic fragment");
        when(rs.getString("source_id")).thenReturn("runbook-md-01");
        when(rs.getString("source_version")).thenReturn("v1");
        when(rs.getString("sha256")).thenReturn("0".repeat(64));
        when(rs.getInt("end_code_point")).thenReturn(15);
        when(rs.getTimestamp("ingested_at")).thenReturn(Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));
        when(rs.getDouble("similarity")).thenReturn(0.9);
        return rs;
    }

    private static Source source() {
        return new Source("runbook-md-01", "runbook-synthetique.md", "v1",
                LocalDate.of(2026, 1, 1), "poc", "rag-service",
                Set.of("MINDOPS_VIEWER"), "0".repeat(64));
    }

    private static float[] vector() {
        float[] vector = new float[768];
        vector[0] = 1;
        return vector;
    }
}
