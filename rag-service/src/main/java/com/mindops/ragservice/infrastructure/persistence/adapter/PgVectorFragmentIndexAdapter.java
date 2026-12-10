package com.mindops.ragservice.infrastructure.persistence.adapter;

import com.mindops.ragservice.application.model.IndexedFragment;
import com.mindops.ragservice.application.port.out.FragmentIndexPort;
import com.mindops.ragservice.application.exception.IndexException;
import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;

public final class PgVectorFragmentIndexAdapter implements FragmentIndexPort {
    private final JdbcTemplate jdbc;
    private final int dimensions;

    public PgVectorFragmentIndexAdapter(JdbcTemplate jdbc, int dimensions) {
        this.jdbc = java.util.Objects.requireNonNull(jdbc);
        this.dimensions = dimensions;
        if (dimensions != 768) {
            throw new IllegalArgumentException("The approved Gemini embedding dimension is 768");
        }
    }

    @Override
    public void upsert(IndexedFragment fragment) {
        try {
            String sql = """
                    INSERT INTO rag_fragment_index
                    (id, content, source_id, source_version, source_date, environment, service,
                     roles, sha256, start_code_point, end_code_point, ingested_at, embedding)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS vector(768)))
                    ON CONFLICT (id) DO UPDATE SET
                      content = EXCLUDED.content,
                      source_id = EXCLUDED.source_id,
                      source_version = EXCLUDED.source_version,
                      source_date = EXCLUDED.source_date,
                      environment = EXCLUDED.environment,
                      service = EXCLUDED.service,
                      roles = EXCLUDED.roles,
                      sha256 = EXCLUDED.sha256,
                      start_code_point = EXCLUDED.start_code_point,
                      end_code_point = EXCLUDED.end_code_point,
                      ingested_at = EXCLUDED.ingested_at,
                      embedding = EXCLUDED.embedding
                    """;
            jdbc.update(sql, ps -> bind(ps, fragment));
        } catch (RuntimeException e) {
            throw new IndexException(IndexException.Reason.STORAGE_FAILED);
        }
    }

    @Override
    public Optional<IndexedFragment> findById(String id) {
        try {
            return jdbc.query("""
                    SELECT id, content, source_id, source_version, source_date, environment, service,
                           roles, sha256, start_code_point, end_code_point, ingested_at,
                           embedding::text AS embedding
                    FROM rag_fragment_index WHERE id = ?
                    """, rs -> rs.next() ? Optional.of(map(rs)) : Optional.empty(), id);
        } catch (RuntimeException e) {
            throw new IndexException(IndexException.Reason.STORAGE_FAILED);
        }
    }

    private void bind(PreparedStatement ps, IndexedFragment fragment) throws SQLException {
        ps.setString(1, fragment.id());
        ps.setString(2, fragment.text());
        ps.setString(3, fragment.sourceId());
        ps.setString(4, fragment.version());
        ps.setObject(5, fragment.sourceDate());
        ps.setString(6, fragment.environment());
        ps.setString(7, fragment.service());
        Array roles = ps.getConnection().createArrayOf("text",
                fragment.roles().toArray(new String[0]));
        ps.setArray(8, roles);
        ps.setString(9, fragment.sha256());
        ps.setInt(10, fragment.startCodePoint());
        ps.setInt(11, fragment.endCodePoint());
        ps.setTimestamp(12, Timestamp.from(fragment.ingestedAt()));
        ps.setString(13, vectorLiteral(fragment.embedding()));
    }

    private String vectorLiteral(float[] embedding) {
        if (embedding.length != dimensions) {
            throw new IllegalArgumentException("Unexpected embedding dimension");
        }
        String values = java.util.stream.IntStream.range(0, embedding.length)
                .mapToObj(i -> Float.toString(embedding[i]))
                .collect(Collectors.joining(","));
        return "[" + values + "]";
    }

    private IndexedFragment map(ResultSet rs) throws SQLException {
        Array roles = rs.getArray("roles");
        String[] values = roles == null ? new String[0] : (String[]) roles.getArray();
        java.sql.Date sourceDate = rs.getDate("source_date");
        return new IndexedFragment(rs.getString("id"), rs.getString("content"),
                rs.getString("source_id"), rs.getString("source_version"),
                sourceDate == null ? null : sourceDate.toLocalDate(), rs.getString("environment"),
                rs.getString("service"), java.util.Arrays.asList(values),
                rs.getString("sha256"), rs.getInt("start_code_point"),
                rs.getInt("end_code_point"), rs.getTimestamp("ingested_at").toInstant(),
                parseVector(rs.getString("embedding")));
    }

    private float[] parseVector(String literal) {
        if (literal == null || literal.length() < 2
                || literal.charAt(0) != '[' || literal.charAt(literal.length() - 1) != ']') {
            throw new IllegalArgumentException("Invalid stored embedding");
        }
        String[] components = literal.substring(1, literal.length() - 1).split(",", -1);
        if (components.length != dimensions) {
            throw new IllegalArgumentException("Unexpected stored embedding dimension");
        }
        float[] embedding = new float[dimensions];
        for (int i = 0; i < components.length; i++) {
            embedding[i] = Float.parseFloat(components[i]);
            if (!Float.isFinite(embedding[i])) {
                throw new IllegalArgumentException("Invalid stored embedding value");
            }
        }
        return embedding;
    }
}
