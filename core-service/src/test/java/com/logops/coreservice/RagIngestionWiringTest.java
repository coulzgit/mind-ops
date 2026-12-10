package com.logops.coreservice;

import static org.assertj.core.api.Assertions.assertThat;

import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.port.in.IngestAndIndexDocumentPort;
import com.mindops.ragservice.application.port.in.IngestDocumentPort;
import com.mindops.ragservice.infrastructure.config.IngestionLimits;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Profiles;
import org.springframework.util.ClassUtils;

@SpringBootTest(properties = {
        "mindops.rag.ingestion.enabled=true",
        "mindops.rag.ingestion.source-directory=../ai/rag/eval/fixtures",
        "mindops.rag.ingestion.catalog=../ai/rag/eval/fixtures/sources.tsv"
})
class RagIngestionWiringTest {
    @Autowired IngestDocumentPort ingestion;
    @Autowired IngestionLimits limits;
    @Autowired ApplicationContext context;

    @Test
    void applicationYamlDeclaresTheCodeDefaultLimits() {
        assertThat(limits).isEqualTo(IngestionLimits.defaults());
    }

    @Test
    void enablesConfiguredIngestionInCore() {
        var identity = new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_ADMIN"));
        assertThat(ingestion.ingest("runbook-md-01", identity))
                .isNotEmpty()
                .anySatisfy(fragment -> assertThat(fragment.text()).contains("Runbook synthétique"));
        assertThat(ClassUtils.isPresent("org.springframework.ai.ollama.OllamaChatModel",
                getClass().getClassLoader())).isFalse();
        assertThat(ClassUtils.isPresent("org.springframework.ai.vectorstore.pgvector.PgVectorStore",
                getClass().getClassLoader())).isFalse();
        assertThat(context.getBeansOfType(IngestAndIndexDocumentPort.class)).isEmpty();
    }

    @Test
    void enablesTheGeminiEmbeddingModelOnlyWithTheOptInProfile() throws ClassNotFoundException {
        String modelName = "org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel";
        boolean indexingProfileActive = context.getEnvironment().acceptsProfiles(Profiles.of("rag-indexing"));
        boolean modelAvailable = ClassUtils.isPresent(modelName, getClass().getClassLoader());

        if (indexingProfileActive) {
            assertThat(modelAvailable).isTrue();
            assertThat(context.getBeanNamesForType(ClassUtils.forName(modelName, getClass().getClassLoader())))
                    .hasSize(1);
        } else if (modelAvailable) {
            assertThat(context.getBeanNamesForType(ClassUtils.forName(modelName, getClass().getClassLoader())))
                    .isEmpty();
        }
    }
}
