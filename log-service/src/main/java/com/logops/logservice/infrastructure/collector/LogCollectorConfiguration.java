package com.logops.logservice.infrastructure.collector;

import com.logops.logservice.application.usecase.IngestLogEventUseCase;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(LogCollectorProperties.class)
public class LogCollectorConfiguration {

    @Bean
    LogEventMapper logEventMapper() {
        return new LogEventMapper();
    }

    @Bean
    IngestLogEventUseCase ingestLogEventUseCase() {
        return new IngestLogEventUseCase();
    }
}
