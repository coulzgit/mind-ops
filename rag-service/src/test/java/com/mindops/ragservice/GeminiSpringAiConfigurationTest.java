package com.mindops.ragservice;

import org.junit.jupiter.api.Test;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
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

@SpringBootTest(classes = GeminiSpringAiConfigurationTest.Configuration.class, properties = {
        "spring.main.web-application-type=none",
        "spring.ai.model.chat=google-genai",
        "spring.ai.model.embedding=none",
        "spring.ai.model.embedding.text=google-genai",
        "spring.ai.google.genai.api-key=synthetic-placeholder",
        "spring.ai.google.genai.embedding.api-key=synthetic-placeholder",
        "spring.ai.google.genai.chat.options.model=gemini-flash-latest",
        "spring.ai.google.genai.chat.options.temperature=0.2",
        "spring.ai.google.genai.chat.options.max-output-tokens=2048",
        "spring.ai.google.genai.chat.options.candidate-count=1",
        "spring.ai.google.genai.chat.options.google-search-retrieval=false",
        "spring.ai.google.genai.chat.options.include-server-side-tool-invocations=false",
        "spring.ai.google.genai.embedding.text.options.model=gemini-embedding-001",
        "spring.ai.google.genai.embedding.text.options.dimensions=768",
        "spring.ai.google.genai.embedding.text.options.task-type=RETRIEVAL_DOCUMENT",
        "spring.ai.vectorstore.pgvector.initialize-schema=false"
})
class GeminiSpringAiConfigurationTest {
    @Autowired
    private ApplicationContext context;

    @Test
    void selectsGeminiModelsWithoutCreatingOllamaModelsOrContactingServices() {
        assertThat(context.getBeansOfType(GoogleGenAiChatModel.class)).hasSize(1);
        assertThat(context.getBeansOfType(GoogleGenAiTextEmbeddingModel.class)).hasSize(1);
        assertThat(context.getBeansOfType(OllamaChatModel.class)).isEmpty();
        assertThat(context.getBeansOfType(OllamaEmbeddingModel.class)).isEmpty();
        assertThat(context.getBeansOfType(PgVectorStore.class)).hasSize(1);

        GoogleGenAiChatOptions chatOptions = context.getBean(GoogleGenAiChatModel.class).getOptions();
        assertThat(chatOptions.getModel()).isEqualTo("gemini-flash-latest");
        assertThat(chatOptions.getTemperature()).isEqualTo(0.2);
        assertThat(chatOptions.getMaxOutputTokens()).isEqualTo(2048);
        assertThat(chatOptions.getCandidateCount()).isEqualTo(1);
        assertThat(chatOptions.getGoogleSearchRetrieval()).isFalse();
        assertThat(chatOptions.getIncludeServerSideToolInvocations()).isFalse();
        assertThat(context.getBean(GoogleGenAiTextEmbeddingModel.class).options.getTaskType())
                .isEqualTo(GoogleGenAiTextEmbeddingOptions.TaskType.RETRIEVAL_DOCUMENT);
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
