package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.application.port.out.DocumentReader;
import com.mindops.ragservice.application.port.out.DocumentStorage;
import com.mindops.ragservice.application.port.out.SourceCatalog;
import com.mindops.ragservice.application.service.SecretDetector;
import com.mindops.ragservice.application.service.TextChunker;
import com.mindops.ragservice.application.usecase.IngestDocumentUseCase;
import com.mindops.ragservice.infrastructure.catalog.TrustedSourceCatalog;
import com.mindops.ragservice.infrastructure.ingestion.StoredDocumentReader;
import com.mindops.ragservice.infrastructure.storage.LocalDocumentStorage;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "mindops.rag.ingestion", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(IngestionLimits.class)
public class RagIngestionConfiguration {
    @Bean
    @ConditionalOnMissingBean(DocumentStorage.class)
    DocumentStorage localDocumentStorage(@Value("${mindops.rag.ingestion.source-directory}") Path directory)
            throws IOException {
        return new LocalDocumentStorage(directory);
    }

    @Bean
    IngestDocumentPort ingestDocument(DocumentStorage storage,
            @Value("${mindops.rag.ingestion.catalog}") Path catalog, IngestionLimits limits) throws IOException {
        return new IngestDocumentUseCase(new TrustedSourceCatalog(catalog), new StoredDocumentReader(storage, limits),
                new SecretDetector(), new TextChunker(limits.chunkMaxLength()), Clock.systemUTC());
    }
}
