package com.mindops.ragservice.application.port.out;

import com.mindops.ragservice.application.model.FragmentSearchMatch;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import java.util.List;

public interface FragmentSearchPort {
    List<FragmentSearchMatch> search(float[] queryEmbedding, VerifiedIdentity identity,
                                     List<Source> authorizedSources, int maxResults);
}
