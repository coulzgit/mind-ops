package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.in.AnswerQuestionPort;
import com.mindops.ragservice.application.port.in.SearchFragmentsPort;
import com.mindops.ragservice.application.port.out.TextGenerationPort;
import com.mindops.ragservice.application.usecase.AnswerQuestionUseCase;
import com.mindops.ragservice.infrastructure.generation.GeminiTextGenerationAdapter;
import com.mindops.ragservice.infrastructure.web.RagAnswerRequestSizeLimitFilter;
import com.mindops.ragservice.presentation.AnswerQuestionController;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "mindops.rag.generation", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(RagGenerationLimits.class)
@Import(AnswerQuestionController.class)
public class RagGenerationConfiguration {
    @Bean
    TextGenerationPort geminiTextGeneration(ChatModel model) {
        return new GeminiTextGenerationAdapter(model);
    }

    @Bean
    AnswerQuestionPort answerQuestion(SearchFragmentsPort search, TextGenerationPort generation,
                                      RagGenerationLimits limits) {
        return new AnswerQuestionUseCase(search, generation, limits.maxContextFragments(),
                limits.maxQuestionCodePoints(), limits.maxContextCodePoints());
    }

    @Bean
    FilterRegistrationBean<RagAnswerRequestSizeLimitFilter> ragAnswerRequestSizeLimitFilter(
            RagGenerationLimits limits) {
        var registration = new FilterRegistrationBean<>(
                new RagAnswerRequestSizeLimitFilter(limits.maxRequestBytes()));
        registration.addUrlPatterns("/api/rag/answers");
        registration.setOrder(Ordered.LOWEST_PRECEDENCE);
        return registration;
    }
}
