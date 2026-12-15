package com.mindops.ragservice.evaluation;

import com.mindops.ragservice.application.model.SearchDataClassification;
import com.mindops.ragservice.application.model.SearchResult;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.SearchFragmentsPort;
import java.util.List;
import java.util.Objects;

final class RecordingSearchFragmentsPort implements SearchFragmentsPort {
    private final SearchFragmentsPort delegate;
    private List<SearchResult> lastResults;

    RecordingSearchFragmentsPort(SearchFragmentsPort delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    @Override
    public List<SearchResult> search(String query, SearchDataClassification classification,
                                     VerifiedIdentity identity, int maxResults) {
        lastResults = delegate.search(query, classification, identity, maxResults);
        return lastResults;
    }

    void reset() {
        lastResults = null;
    }

    List<SearchResult> lastResults() {
        if (lastResults == null) {
            throw new IllegalStateException("RAG answer did not execute a search");
        }
        return lastResults;
    }
}
