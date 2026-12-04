package com.logops.logservice.infrastructure.classification;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(LogClassificationProperties.class)
public class DeterministicLogClassificationConfiguration {

    @Bean
    LogKeywordNormalizer logKeywordNormalizer() {
        return new LogKeywordNormalizer();
    }

    @Bean
    LogSeverityMapper logSeverityMapper(LogClassificationProperties properties) {
        return new LogSeverityMapper(properties.getSeverities());
    }

    @Bean
    DeterministicLogClassifier deterministicLogClassifier(
            LogClassificationProperties properties,
            LogKeywordNormalizer normalizer,
            LogSeverityMapper severityMapper) {
        return new DeterministicLogClassifier(properties, normalizer, severityMapper);
    }
}
