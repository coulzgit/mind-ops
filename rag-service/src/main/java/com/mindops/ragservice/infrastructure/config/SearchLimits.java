package com.mindops.ragservice.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("mindops.rag.search")
public record SearchLimits(@DefaultValue("5") int maxResults) {
    public SearchLimits {
        if (maxResults < 1) {
            throw new IllegalArgumentException("mindops.rag.search.max-results must be positive");
        }
    }
}
