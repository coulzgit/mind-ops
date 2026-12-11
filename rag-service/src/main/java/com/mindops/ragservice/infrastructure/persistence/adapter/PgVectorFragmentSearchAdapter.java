package com.mindops.ragservice.infrastructure.persistence.adapter;

import com.mindops.ragservice.application.exception.SearchException;
import com.mindops.ragservice.application.model.FragmentSearchMatch;
import com.mindops.ragservice.application.model.SearchPolicy;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.out.FragmentSearchPort;
import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.ResultSetExtractor;

public final class PgVectorFragmentSearchAdapter implements FragmentSearchPort {
    private static final int DIMENSIONS = 768;
    private static final String SEARCH_SQL = """
            SELECT indexed.id, indexed.content, indexed.source_id, indexed.source_version,
                   indexed.source_date, indexed.sha256, indexed.start_code_point,
                   indexed.end_code_point, indexed.ingested_at,
                   1 - (indexed.embedding <=> CAST(? AS vector(768))) AS similarity
            FROM rag_fragment_index AS indexed
            WHERE EXISTS (
                    SELECT 1
                    FROM unnest(CAST(? AS text[]), CAST(? AS text[]), CAST(? AS text[]))
                         AS authorized(source_id, source_version, sha256)
                    WHERE authorized.source_id = indexed.source_id
                      AND authorized.source_version = indexed.source_version
                      AND authorized.sha256 = indexed.sha256
                  )
              AND indexed.environment = ?
              AND indexed.service = ?
              AND indexed.roles && CAST(? AS text[])
            ORDER BY indexed.embedding <=> CAST(? AS vector(768))
            LIMIT ?
            """;

    private final JdbcTemplate jdbc;

    public PgVectorFragmentSearchAdapter(JdbcTemplate jdbc) {
        this.jdbc = java.util.Objects.requireNonNull(jdbc);
    }

    @Override
    public List<FragmentSearchMatch> search(float[] queryEmbedding, VerifiedIdentity identity,
                                            List<Source> authorizedSources, int maxResults) {
        if (identity == null || authorizedSources == null || maxResults < 1
                || maxResults > SearchPolicy.ABSOLUTE_MAX_RESULTS) {
            throw new SearchException(SearchException.Reason.INVALID_QUERY);
        }
        validateVector(queryEmbedding);
        if (authorizedSources.isEmpty()) {
            return List.of();
        }
        try {
            PreparedStatementSetter binder = ps -> bind(ps, queryEmbedding, identity, authorizedSources, maxResults);
            ResultSetExtractor<List<FragmentSearchMatch>> extractor = this::readMatches;
            return jdbc.query(SEARCH_SQL, binder, extractor);
        } catch (RuntimeException e) {
            throw new SearchException(SearchException.Reason.STORAGE_FAILED);
        }
    }

    private void bind(PreparedStatement ps, float[] vector, VerifiedIdentity identity,
                      List<Source> sources, int maxResults) throws SQLException {
        ps.setString(1, vectorLiteral(vector));
        var sorted = sources.stream().sorted(java.util.Comparator.comparing(Source::id)).toList();
        ps.setArray(2, textArray(ps, sorted.stream().map(Source::id).toArray(String[]::new)));
        ps.setArray(3, textArray(ps, sorted.stream().map(Source::version).toArray(String[]::new)));
        ps.setArray(4, textArray(ps, sorted.stream().map(Source::sha256).toArray(String[]::new)));
        ps.setString(5, identity.environment());
        ps.setString(6, identity.service());
        ps.setArray(7, textArray(ps, identity.roles().stream().sorted().toArray(String[]::new)));
        ps.setString(8, vectorLiteral(vector));
        ps.setInt(9, maxResults);
    }

    private Array textArray(PreparedStatement ps, String[] values) throws SQLException {
        return ps.getConnection().createArrayOf("text", values);
    }

    private List<FragmentSearchMatch> readMatches(ResultSet rs) throws SQLException {
        var matches = new java.util.ArrayList<FragmentSearchMatch>();
        while (rs.next()) {
            java.sql.Date date = rs.getDate("source_date");
            Timestamp indexedAt = rs.getTimestamp("ingested_at");
            matches.add(new FragmentSearchMatch(rs.getString("id"), rs.getString("content"),
                    rs.getString("source_id"), rs.getString("source_version"),
                    date == null ? null : date.toLocalDate(), rs.getString("sha256"),
                    rs.getInt("start_code_point"), rs.getInt("end_code_point"),
                    indexedAt.toInstant(), rs.getDouble("similarity")));
        }
        return List.copyOf(matches);
    }

    private void validateVector(float[] vector) {
        if (vector == null || vector.length != DIMENSIONS) {
            throw new SearchException(SearchException.Reason.INVALID_VECTOR);
        }
        boolean nonZero = false;
        for (float value : vector) {
            if (!Float.isFinite(value)) {
                throw new SearchException(SearchException.Reason.INVALID_VECTOR);
            }
            nonZero |= value != 0;
        }
        if (!nonZero) {
            throw new SearchException(SearchException.Reason.INVALID_VECTOR);
        }
    }

    private String vectorLiteral(float[] vector) {
        return "[" + java.util.stream.IntStream.range(0, vector.length)
                .mapToObj(i -> Float.toString(vector[i])).collect(Collectors.joining(",")) + "]";
    }
}
