package com.logops.logservice.infrastructure.config;

import com.logops.logservice.application.port.in.AnalyzeLogPort;
import com.logops.logservice.application.port.in.IngestLogEventPort;
import com.logops.logservice.application.port.out.LogAnalysisRepositoryPort;
import com.logops.logservice.application.port.out.LogClassifierPort;
import com.logops.logservice.application.port.out.LogEventRepositoryPort;
import com.logops.logservice.application.usecase.AnalyzeLogUseCase;
import com.logops.logservice.application.usecase.IngestLogEventUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class LogUseCaseConfiguration {

    @Bean
    IngestLogEventPort ingestLogEventUseCase(LogEventRepositoryPort repository) {
        return new IngestLogEventUseCase(repository);
    }

    @Bean
    AnalyzeLogPort analyzeLogUseCase(
            LogClassifierPort classifier,
            LogAnalysisRepositoryPort repository) {
        return new AnalyzeLogUseCase(classifier, repository);
    }
}
