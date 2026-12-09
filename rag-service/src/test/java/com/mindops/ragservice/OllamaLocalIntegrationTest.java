package com.mindops.ragservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaEmbeddingOptions;
import org.springframework.ai.ollama.management.ModelManagementOptions;
import org.springframework.ai.ollama.management.PullModelStrategy;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_OLLAMA_MODEL", matches = ".+")
class OllamaLocalIntegrationTest {
    @Test
    void embedsSyntheticTextWithAnAlreadyInstalledLocalModel() {
        var model = model("http://127.0.0.1:11434", System.getenv("MINDOPS_TEST_OLLAMA_MODEL"));
        assertThat(model.embed("Synthetic runbook: restart the fictional service.")).isNotEmpty();
    }

    static OllamaEmbeddingModel model(String url, String modelName) {
        var api = OllamaApi.builder().baseUrl(url).build();
        var options = OllamaEmbeddingOptions.builder()
                .model(modelName).build();
        var management = ModelManagementOptions.builder().pullModelStrategy(PullModelStrategy.NEVER).build();
        return OllamaEmbeddingModel.builder().ollamaApi(api).options(options)
                .modelManagementOptions(management).build();
    }
}
