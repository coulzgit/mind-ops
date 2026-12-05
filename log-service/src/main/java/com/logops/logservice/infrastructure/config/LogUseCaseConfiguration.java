package com.logops.logservice.infrastructure.config;

import com.logops.logservice.application.port.out.LogAnalysisRepository;
import com.logops.logservice.application.port.out.LogClassifier;
import com.logops.logservice.application.port.out.LogEventRepository;
import com.logops.logservice.application.usecase.AnalyzeLogUseCase;
import com.logops.logservice.application.usecase.IngestLogEventUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class LogUseCaseConfiguration {

    @Bean
    IngestLogEventUseCase ingestLogEventUseCase(LogEventRepository repository) {
        return new IngestLogEventUseCase(repository);
    }

    @Bean
    AnalyzeLogUseCase analyzeLogUseCase(
            LogClassifier classifier,
            LogAnalysisRepository repository) {
        return new AnalyzeLogUseCase(classifier, repository);
    }
}
