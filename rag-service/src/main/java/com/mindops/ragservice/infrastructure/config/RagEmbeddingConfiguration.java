package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.infrastructure.embedding.GeminiEmbeddingAdapter;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnExpression("${mindops.rag.indexing.enabled:false} or ${mindops.rag.search.enabled:false}")
public class RagEmbeddingConfiguration {
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel")
    @ConditionalOnBean(type = "org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel")
    static class GeminiConfiguration {
        @Bean
        @ConditionalOnMissingBean(EmbeddingPort.class)
        EmbeddingPort geminiEmbeddingPort(GoogleGenAiTextEmbeddingModel model) {
            return new GeminiEmbeddingAdapter(model);
        }
    }
}
