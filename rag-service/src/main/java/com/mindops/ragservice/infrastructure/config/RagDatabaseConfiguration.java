package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.infrastructure.persistence.RagDatabaseResources;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnExpression("${mindops.rag.indexing.enabled:false} or ${mindops.rag.search.enabled:false}")
public class RagDatabaseConfiguration {
    @Bean(destroyMethod = "close")
    @ConditionalOnMissingBean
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
}
