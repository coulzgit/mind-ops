package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.in.IngestAndIndexDocumentPort;
import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.application.port.in.IndexFragmentsPort;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.FragmentIndexPort;
import com.mindops.ragservice.application.usecase.IndexFragmentsUseCase;
import com.mindops.ragservice.application.usecase.IngestAndIndexDocumentUseCase;
import com.mindops.ragservice.infrastructure.embedding.GeminiEmbeddingAdapter;
import com.mindops.ragservice.infrastructure.persistence.RagDatabaseResources;
import com.mindops.ragservice.infrastructure.persistence.adapter.PgVectorFragmentIndexAdapter;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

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

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnMissingBean(FragmentIndexPort.class)
    static class PgVectorConfiguration {
        @Bean(destroyMethod = "close")
        RagDatabaseResources ragDatabaseResources(
                @Value("${mindops.rag.indexing.database.url}") String url,
                @Value("${spring.datasource.url:}") String primaryDatabaseUrl,
                @Value("${mindops.rag.indexing.database.application-user}") String applicationUser,
                @Value("${mindops.rag.indexing.database.application-password}") String applicationPassword,
                @Value("${mindops.rag.indexing.database.migration-user}") String migrationUser,
                @Value("${mindops.rag.indexing.database.migration-password}") String migrationPassword) {
            return new RagDatabaseResources(url, primaryDatabaseUrl, applicationUser, applicationPassword,
                    migrationUser, migrationPassword);
        }

        @Bean
        FragmentIndexPort pgVectorFragmentIndex(RagDatabaseResources database) {
            return new PgVectorFragmentIndexAdapter(database.jdbcTemplate(), 768);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel")
    @ConditionalOnBean(type = "org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel")
    static class GeminiEmbeddingConfiguration {
        @Bean
        @ConditionalOnMissingBean(EmbeddingPort.class)
        EmbeddingPort geminiEmbeddingPort(GoogleGenAiTextEmbeddingModel model) {
            return new GeminiEmbeddingAdapter(model);
        }
    }
}
