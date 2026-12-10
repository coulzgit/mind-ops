package com.mindops.ragservice.infrastructure;

import com.mindops.ragservice.application.IngestDocument;
import com.mindops.ragservice.application.SecretDetector;
import com.mindops.ragservice.application.TextChunker;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "mindops.rag.ingestion", name = "enabled", havingValue = "true")
public class RagIngestionConfiguration {
    @Bean
    @ConditionalOnMissingBean(DocumentStorage.class)
    DocumentStorage localDocumentStorage(@Value("${mindops.rag.ingestion.source-directory}") Path directory)
            throws IOException {
        return new LocalDocumentStorage(directory);
    }

    @Bean
    IngestDocument ingestDocument(DocumentStorage storage,
            @Value("${mindops.rag.ingestion.catalog}") Path catalog,
            @Value("${mindops.rag.ingestion.chunk-max-length:" + TextChunker.MAX_LENGTH + "}") int chunkMaxLength,
            @Value("${mindops.rag.ingestion.max-file-bytes:" + StoredDocumentReader.MAX_FILE_BYTES + "}")
                    int maxFileBytes) throws IOException {
        return new IngestDocument(new TrustedSourceCatalog(catalog),
                new StoredDocumentReader(storage, maxFileBytes),
                new SecretDetector(), new TextChunker(chunkMaxLength), Clock.systemUTC());
    }
}
