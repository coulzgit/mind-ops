package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.in.IngestAndIndexDocumentPort;
import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.application.port.in.IndexFragmentsPort;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.FragmentIndexPort;
import com.mindops.ragservice.application.usecase.IndexFragmentsUseCase;
import com.mindops.ragservice.application.usecase.IngestAndIndexDocumentUseCase;
import com.mindops.ragservice.infrastructure.persistence.RagDatabaseResources;
import com.mindops.ragservice.infrastructure.persistence.adapter.PgVectorFragmentIndexAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "mindops.rag.indexing", name = "enabled", havingValue = "true")
public class RagIndexingConfiguration {
    @Bean
    @ConditionalOnMissingBean(IndexFragmentsPort.class)
    IndexFragmentsPort indexFragments(EmbeddingPort embeddings, FragmentIndexPort index) {
        return new IndexFragmentsUseCase(embeddings, index);
    }

    @Bean
    @ConditionalOnMissingBean(IngestAndIndexDocumentPort.class)
    IngestAndIndexDocumentPort ingestAndIndexDocument(
            IngestDocumentPort ingestion, IndexFragmentsPort indexing) {
        return new IngestAndIndexDocumentUseCase(ingestion, indexing);
    }

    @Bean
    @ConditionalOnMissingBean(FragmentIndexPort.class)
    FragmentIndexPort pgVectorFragmentIndex(RagDatabaseResources database) {
        return new PgVectorFragmentIndexAdapter(database.jdbcTemplate(), 768);
    }
}
