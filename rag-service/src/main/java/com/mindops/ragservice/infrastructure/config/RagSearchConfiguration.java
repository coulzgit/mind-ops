package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.in.SearchFragmentsPort;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.FragmentSearchPort;
import com.mindops.ragservice.application.port.out.SourceDirectory;
import com.mindops.ragservice.application.usecase.SearchFragmentsUseCase;
import com.mindops.ragservice.infrastructure.catalog.TrustedSourceCatalog;
import com.mindops.ragservice.infrastructure.persistence.RagDatabaseResources;
import com.mindops.ragservice.infrastructure.persistence.adapter.PgVectorFragmentSearchAdapter;
import java.io.IOException;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "mindops.rag.search", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(SearchLimits.class)
public class RagSearchConfiguration {
    @Bean
    @ConditionalOnMissingBean(SearchFragmentsPort.class)
    SearchFragmentsPort searchFragments(EmbeddingPort embeddings, FragmentSearchPort index,
                                        SourceDirectory sources, SearchLimits limits) {
        return new SearchFragmentsUseCase(embeddings, index, sources, limits.maxResults());
    }

    @Bean
    @ConditionalOnMissingBean(FragmentSearchPort.class)
    FragmentSearchPort pgVectorFragmentSearch(RagDatabaseResources database) {
        return new PgVectorFragmentSearchAdapter(database.jdbcTemplate());
    }

    @Bean
    @ConditionalOnMissingBean(SourceDirectory.class)
    SourceDirectory trustedSourceDirectory(@Value("${mindops.rag.ingestion.catalog}") Path catalog)
            throws IOException {
        return new TrustedSourceCatalog(catalog);
    }
}
