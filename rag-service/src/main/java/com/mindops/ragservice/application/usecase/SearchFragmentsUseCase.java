package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.exception.SearchException;
import com.mindops.ragservice.application.model.FragmentSearchMatch;
import com.mindops.ragservice.application.model.SearchResult;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.SourceReference;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.SearchFragmentsPort;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.FragmentSearchPort;
import com.mindops.ragservice.application.port.out.SourceDirectory;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class SearchFragmentsUseCase implements SearchFragmentsPort {
    private static final int EMBEDDING_DIMENSIONS = 768;
    private final EmbeddingPort embeddings;
    private final FragmentSearchPort search;
    private final SourceDirectory sources;
    private final int configuredMaxResults;

    public SearchFragmentsUseCase(EmbeddingPort embeddings, FragmentSearchPort search,
                                  SourceDirectory sources, int configuredMaxResults) {
        this.embeddings = Objects.requireNonNull(embeddings);
        this.search = Objects.requireNonNull(search);
        this.sources = Objects.requireNonNull(sources);
        if (configuredMaxResults < 1) {
            throw new IllegalArgumentException("Configured search maximum must be positive");
        }
        this.configuredMaxResults = configuredMaxResults;
    }

    @Override
    public List<SearchResult> search(String query, VerifiedIdentity identity, int maxResults) {
        validateRequest(query, identity, maxResults);
        Map<String, Source> authorized = authorizedSources(identity);
        if (authorized.isEmpty()) {
            return List.of();
        }
        float[] vector = queryEmbedding(query);
        List<FragmentSearchMatch> matches = search.search(vector, identity, List.copyOf(authorized.values()),
                maxResults);
        if (matches == null || matches.size() > maxResults || matches.stream().anyMatch(Objects::isNull)) {
            throw new SearchException(SearchException.Reason.INVALID_RESPONSE);
        }
        return matches.stream().map(match -> toResult(match, authorized)).toList();
    }

    private void validateRequest(String query, VerifiedIdentity identity, int maxResults) {
        if (identity == null) {
            throw new SearchException(SearchException.Reason.ACCESS_DENIED);
        }
        if (query == null || query.isBlank()) {
            throw new SearchException(SearchException.Reason.INVALID_QUERY);
        }
        if (maxResults < 1 || maxResults > configuredMaxResults) {
            throw new SearchException(SearchException.Reason.INVALID_LIMIT);
        }
    }

    private Map<String, Source> authorizedSources(VerifiedIdentity identity) {
        return sources.allSources().stream()
                .filter(source -> source.environment().equals(identity.environment()))
                .filter(source -> source.service().equals(identity.service()))
                .filter(source -> source.roles().stream().anyMatch(identity.roles()::contains))
                .collect(Collectors.toUnmodifiableMap(Source::id, Function.identity()));
    }

    private float[] queryEmbedding(String query) {
        try {
            float[] vector = embeddings.embedQuery(query);
            if (vector == null || vector.length != EMBEDDING_DIMENSIONS || !hasValidValues(vector)) {
                throw new SearchException(SearchException.Reason.EMBEDDING_FAILED);
            }
            return vector;
        } catch (SearchException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new SearchException(SearchException.Reason.EMBEDDING_FAILED);
        }
    }

    private boolean hasValidValues(float[] vector) {
        boolean nonZero = false;
        for (float value : vector) {
            if (!Float.isFinite(value)) {
                return false;
            }
            nonZero |= value != 0;
        }
        return nonZero;
    }

    private SearchResult toResult(FragmentSearchMatch match, Map<String, Source> authorized) {
        Source source = authorized.get(match.sourceId());
        if (source == null || !source.version().equals(match.sourceVersion())
                || !source.sha256().equals(match.sha256())
                || !match.fragmentId().equals(source.id() + ":" + source.version() + ":" + match.startCodePoint())) {
            throw new SearchException(SearchException.Reason.INDEX_INCONSISTENT);
        }
        SourceReference reference = new SourceReference(source.id(), source.uri(), match.sourceVersion(),
                match.sourceDate(), match.sha256(), match.startCodePoint(), match.endCodePoint(),
                match.ingestedAt());
        return new SearchResult(match.fragmentId(), match.text(), reference, match.similarity());
    }
}
