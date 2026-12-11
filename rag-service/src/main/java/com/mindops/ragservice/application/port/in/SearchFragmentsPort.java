package com.mindops.ragservice.application.port.in;

import com.mindops.ragservice.application.model.SearchResult;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import java.util.List;

public interface SearchFragmentsPort {
    List<SearchResult> search(String query, VerifiedIdentity identity, int maxResults);
}
