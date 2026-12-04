package com.logops.logservice.infrastructure.classification;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(LogClassificationProperties.class)
public class DeterministicLogClassificationConfiguration {

    @Bean
    DeterministicLogClassifier deterministicLogClassifier(
            LogClassificationProperties properties) {
        return new DeterministicLogClassifier(properties);
    }
}
