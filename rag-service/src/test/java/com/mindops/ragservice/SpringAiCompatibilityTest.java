package com.mindops.ragservice;

import org.junit.jupiter.api.Test;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@SpringBootTest(classes = SpringAiCompatibilityTest.Configuration.class, properties = {
        "spring.main.web-application-type=none",
        "spring.ai.model.chat=ollama",
        "spring.ai.model.embedding=ollama",
        "spring.ai.model.embedding.text=none",
        "spring.autoconfigure.exclude=org.springframework.ai.model.google.genai.autoconfigure.embedding.GoogleGenAiEmbeddingConnectionAutoConfiguration",
        "spring.ai.ollama.base-url=http://127.0.0.1:1",
        "spring.ai.ollama.init.pull-model-strategy=never",
        "spring.ai.vectorstore.pgvector.initialize-schema=false"
})
class SpringAiCompatibilityTest {
    @Autowired
    private ApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void startsWithOllamaAndPgvectorComponentsWithoutContactingServices() {
        assertThat(context.getBeansOfType(OllamaChatModel.class)).hasSize(1);
        assertThat(context.getBeansOfType(OllamaEmbeddingModel.class)).hasSize(1);
        assertThat(context.getBeansOfType(PgVectorStore.class)).hasSize(1);
        verify(jdbcTemplate).afterPropertiesSet();
        verifyNoMoreInteractions(jdbcTemplate);
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class Configuration {
        @Bean
        JdbcTemplate jdbcTemplate() {
            return mock(JdbcTemplate.class);
        }
    }
}
