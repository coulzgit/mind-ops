package com.mindops.ragservice;

import com.google.genai.Client;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Isolated real Gemini call with a synthetic prompt only; disabled unless explicitly enabled.
 */
@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_GEMINI", matches = "true")
class GeminiLiveIntegrationTest {
    private static final String MODEL = "gemini-flash-latest";

    @Test
    void generatesTextFromSyntheticPrompt() {
        String apiKey = System.getenv("GEMINI_API_KEY");
        assertThat(apiKey).as("GEMINI_API_KEY").isNotBlank();
        var options = GoogleGenAiChatOptions.builder()
                .model(MODEL).temperature(0.2).maxOutputTokens(2048).candidateCount(1).build();
        var model = GoogleGenAiChatModel.builder()
                .genAiClient(Client.builder().apiKey(apiKey).build())
                .options(options).build();

        var response = model.call(new Prompt("Explain how AI works in a few words"));

        assertThat(response.getResult()).isNotNull();
        assertThat(response.getResult().getOutput().getText()).isNotBlank();
    }
}
