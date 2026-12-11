package com.mindops.ragservice.infrastructure.config;

import com.mindops.ragservice.application.port.in.IngestAndIndexDocumentPort;
import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.application.port.in.IndexFragmentsPort;
import com.mindops.ragservice.application.port.out.EmbeddingPort;
import com.mindops.ragservice.application.port.out.FragmentIndexPort;
import com.mindops.ragservice.infrastructure.embedding.GeminiEmbeddingAdapter;
import com.mindops.ragservice.infrastructure.persistence.RagDatabaseResources;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RagIndexingConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(RagIndexingConfiguration.class, RagEmbeddingConfiguration.class);

    @Test
    void doesNotCreateIndexingBeansByDefault() {
        contextRunner.run(context -> {
            assertThat(context).doesNotHaveBean(IndexFragmentsPort.class);
            assertThat(context).doesNotHaveBean(IngestAndIndexDocumentPort.class);
        });
    }

    @Test
    void wiresThePipelineWhenEnabledAndPortsAreProvided() {
        contextRunner.withPropertyValues("mindops.rag.indexing.enabled=true")
                .withBean(EmbeddingPort.class, () -> text -> new float[768])
                .withBean(FragmentIndexPort.class, () -> mock(FragmentIndexPort.class))
                .withBean(IngestDocumentPort.class, () -> mock(IngestDocumentPort.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(IndexFragmentsPort.class);
                    assertThat(context).hasSingleBean(IngestAndIndexDocumentPort.class);
                    assertThat(context).doesNotHaveBean(RagDatabaseResources.class);
                });
    }

    @Test
    void wiresTheGeminiEmbeddingAdapterWhenItsModelIsAvailable() {
        contextRunner.withPropertyValues("mindops.rag.indexing.enabled=true")
                .withBean(GoogleGenAiTextEmbeddingModel.class, () -> mock(GoogleGenAiTextEmbeddingModel.class))
                .withBean(FragmentIndexPort.class, () -> mock(FragmentIndexPort.class))
                .withBean(IngestDocumentPort.class, () -> mock(IngestDocumentPort.class))
                .run(context -> {
                    assertThat(context.getBean(EmbeddingPort.class))
                            .isInstanceOf(GeminiEmbeddingAdapter.class);
                    assertThat(context).hasSingleBean(IngestAndIndexDocumentPort.class);
                    assertThat(context).doesNotHaveBean(RagDatabaseResources.class);
                });
    }
}
