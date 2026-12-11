package com.mindops.ragservice.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("mindops.rag.generation")
public record RagGenerationLimits(@DefaultValue("5") int maxContextFragments,
                                  @DefaultValue("1000") int maxQuestionCodePoints,
                                  @DefaultValue("5000") int maxContextCodePoints,
                                  @DefaultValue("8192") int maxRequestBytes) {
    public RagGenerationLimits {
        if (maxContextFragments < 1 || maxContextFragments > 5
                || maxQuestionCodePoints < 1 || maxQuestionCodePoints > 1000
                || maxContextCodePoints < 1 || maxContextCodePoints > 5000
                || maxRequestBytes < 1024 || maxRequestBytes > 8192) {
            throw new IllegalArgumentException("RAG generation limits exceed their safety bounds");
        }
    }
}
