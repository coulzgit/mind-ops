package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.in.AnswerQuestionPort;
import com.mindops.ragservice.application.port.in.SearchFragmentsPort;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RagGenerationConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(RagGenerationConfiguration.class)
            .withBean(ChatModel.class, () -> mock(ChatModel.class))
            .withBean(SearchFragmentsPort.class, () -> mock(SearchFragmentsPort.class));

    @Test
    void generationIsDisabledUnlessExplicitlyEnabled() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(AnswerQuestionPort.class));
    }

    @Test
    void wiresAnswerUseCaseWithApprovedDefaultBounds() {
        contextRunner.withPropertyValues("mindops.rag.generation.enabled=true").run(context -> {
            assertThat(context).hasSingleBean(AnswerQuestionPort.class);
            assertThat(context.getBean(RagGenerationLimits.class))
                    .isEqualTo(new RagGenerationLimits(5, 1000, 5000));
        });
    }

    @Test
    void rejectsConfiguredLimitsAboveTheApprovedBounds() {
        contextRunner.withPropertyValues("mindops.rag.generation.enabled=true",
                        "mindops.rag.generation.max-context-fragments=6")
                .run(context -> assertThat(context).hasFailed());
    }
}
