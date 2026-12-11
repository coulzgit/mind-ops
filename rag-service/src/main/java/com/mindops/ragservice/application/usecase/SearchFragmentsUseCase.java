package com.mindops.ragservice.application.usecase;

import com.mindops.ragservice.application.exception.SearchException;
import com.mindops.ragservice.application.model.FragmentSearchMatch;
import com.mindops.ragservice.application.model.SearchDataClassification;
import com.mindops.ragservice.application.model.SearchPolicy;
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
    private final SearchPolicy policy;

    public SearchFragmentsUseCase(EmbeddingPort embeddings, FragmentSearchPort search,
                                  SourceDirectory sources, SearchPolicy policy) {
        this.embeddings = Objects.requireNonNull(embeddings);
        this.search = Objects.requireNonNull(search);
        this.sources = Objects.requireNonNull(sources);
        this.policy = Objects.requireNonNull(policy);
    }

    @Override
    public List<SearchResult> search(String query, SearchDataClassification classification,
                                     VerifiedIdentity identity, int maxResults) {
        validateRequest(query, classification, identity, maxResults);
        Map<String, Source> authorized = authorizedSources(identity);
        if (authorized.isEmpty()) {
            return List.of();
        }
        if (!policy.syntheticCloudQueriesEnabled()) {
            throw new SearchException(SearchException.Reason.CLOUD_SEARCH_DISABLED);
        }
        float[] vector = queryEmbedding(query);
        List<FragmentSearchMatch> matches = search.search(vector, identity, List.copyOf(authorized.values()),
                maxResults);
        if (matches == null || matches.size() > maxResults || matches.stream().anyMatch(Objects::isNull)) {
            throw new SearchException(SearchException.Reason.INVALID_RESPONSE);
        }
        return matches.stream().map(match -> toResult(match, authorized)).toList();
    }

    private void validateRequest(String query, SearchDataClassification classification,
                                 VerifiedIdentity identity, int maxResults) {
        if (identity == null) {
            throw new SearchException(SearchException.Reason.ACCESS_DENIED);
        }
        if (classification != SearchDataClassification.SYNTHETIC) {
            throw new SearchException(SearchException.Reason.DATA_NOT_APPROVED);
        }
        if (query == null || query.isBlank()) {
            throw new SearchException(SearchException.Reason.INVALID_QUERY);
        }
        if (query.codePointCount(0, query.length()) > policy.maxQueryCodePoints()) {
            throw new SearchException(SearchException.Reason.QUERY_TOO_LONG);
        }
        if (maxResults < 1 || maxResults > policy.maxResults()) {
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
                || !Objects.equals(source.sourceDate(), match.sourceDate())
                || !match.fragmentId().equals(source.id() + ":" + source.version() + ":" + match.startCodePoint())) {
            throw new SearchException(SearchException.Reason.INDEX_INCONSISTENT);
        }
        SourceReference reference = new SourceReference(source.id(), source.uri(), match.sourceVersion(),
                source.sourceDate(), match.sha256(), match.startCodePoint(), match.endCodePoint(),
                match.ingestedAt());
        return new SearchResult(match.fragmentId(), match.text(), reference, match.similarity());
    }
}
