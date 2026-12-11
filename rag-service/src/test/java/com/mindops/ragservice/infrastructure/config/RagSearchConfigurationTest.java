package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.in.SearchFragmentsPort;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.FragmentSearchPort;
import com.mindops.ragservice.application.port.out.SourceDirectory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RagSearchConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(RagSearchConfiguration.class)
            .withBean(EmbeddingPort.class, () -> text -> new float[768])
            .withBean(FragmentSearchPort.class, () -> mock(FragmentSearchPort.class))
            .withBean(SourceDirectory.class, () -> mock(SourceDirectory.class));

    @Test
    void searchIsDisabledUnlessExplicitlyEnabled() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(SearchFragmentsPort.class));
    }

    @Test
    void wiresSearchWithConfiguredResultCeiling() {
        contextRunner.withPropertyValues("mindops.rag.search.enabled=true", "mindops.rag.search.max-results=3",
                        "mindops.rag.search.synthetic-cloud-queries-enabled=true")
                .run(context -> {
                    assertThat(context).hasSingleBean(SearchFragmentsPort.class);
                    assertThat(context.getBean(SearchLimits.class).maxResults()).isEqualTo(3);
                    assertThat(context.getBean(SearchLimits.class).syntheticCloudQueriesEnabled()).isTrue();
                });
    }

    @Test
    void defaultsToFiveAndRejectsNonPositiveCeilings() {
        contextRunner.withPropertyValues("mindops.rag.search.enabled=true").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(SearchLimits.class).maxResults()).isEqualTo(5);
            assertThat(context.getBean(SearchLimits.class).maxQueryCodePoints()).isEqualTo(1000);
            assertThat(context.getBean(SearchLimits.class).syntheticCloudQueriesEnabled()).isFalse();
        });
        contextRunner.withPropertyValues("mindops.rag.search.enabled=true", "mindops.rag.search.max-results=0")
                .run(context -> assertThat(context).hasFailed());
        contextRunner.withPropertyValues("mindops.rag.search.enabled=true", "mindops.rag.search.max-results=6")
                .run(context -> assertThat(context).hasFailed());
        contextRunner.withPropertyValues("mindops.rag.search.enabled=true",
                        "mindops.rag.search.max-query-code-points=1001")
                .run(context -> assertThat(context).hasFailed());
    }
}
