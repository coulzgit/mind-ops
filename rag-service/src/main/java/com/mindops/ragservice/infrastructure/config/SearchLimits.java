package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.model.SearchPolicy;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("mindops.rag.search")
public record SearchLimits(@DefaultValue("5") int maxResults,
                           @DefaultValue("1000") int maxQueryCodePoints,
                           @DefaultValue("false") boolean syntheticCloudQueriesEnabled) {
    public SearchLimits {
        new SearchPolicy(maxResults, maxQueryCodePoints, syntheticCloudQueriesEnabled);
    }

    public SearchPolicy toPolicy() {
        return new SearchPolicy(maxResults, maxQueryCodePoints, syntheticCloudQueriesEnabled);
    }
}
