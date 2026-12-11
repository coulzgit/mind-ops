package com.mindops.ragservice.infrastructure.generation;

import com.mindops.ragservice.application.exception.AnswerGenerationException;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions.ToolChoice.Mode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeminiTextGenerationAdapterTest {
    @Test
    void sendsOnlyExplicitPromptMessagesWithNoToolCallbacks() {
        ChatModel model = mock(ChatModel.class);
        when(model.call(any(Prompt.class))).thenAnswer(invocation -> response("ANSWER\n[[C1]] Fact."));
        var adapter = new GeminiTextGenerationAdapter(model);

        assertThat(adapter.generate("system", "question and context")).isEqualTo("ANSWER\n[[C1]] Fact.");
        var prompt = org.mockito.ArgumentCaptor.forClass(Prompt.class);
        org.mockito.Mockito.verify(model).call(prompt.capture());
        assertThat(prompt.getValue().getSystemMessage().getText()).isEqualTo("system");
        assertThat(prompt.getValue().getUserMessage().getText()).isEqualTo("question and context");
        var options = (GoogleGenAiChatOptions) prompt.getValue().getOptions();
        assertThat(options.getToolCallbacks()).isEmpty();
        assertThat(options.getToolChoice().mode()).isEqualTo(Mode.NONE);
        assertThat(options.getGoogleSearchRetrieval()).isFalse();
        assertThat(options.getIncludeServerSideToolInvocations()).isFalse();
    }

    @Test
    void mapsProviderErrorsAndToolCallsToStableErrorsWithoutProviderDetails() {
        ChatModel failingModel = mock(ChatModel.class);
        when(failingModel.call(any(Prompt.class))).thenThrow(new IllegalStateException("secret-token"));
        assertThatThrownBy(() -> new GeminiTextGenerationAdapter(failingModel).generate("s", "u"))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: PROVIDER_FAILURE")
                .hasNoCause();

        ChatModel toolModel = mock(ChatModel.class);
        ChatResponse toolResponse = mock(ChatResponse.class);
        when(toolModel.call(any(Prompt.class))).thenReturn(toolResponse);
        when(toolResponse.hasToolCalls()).thenReturn(true);
        assertThatThrownBy(() -> new GeminiTextGenerationAdapter(toolModel).generate("s", "u"))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: INVALID_RESPONSE");
    }

    @Test
    void mapsProviderTimeoutsWithoutRetainingTheCause() {
        ChatModel model = mock(ChatModel.class);
        when(model.call(any(Prompt.class)))
                .thenThrow(new CompletionException(new TimeoutException("private provider details")));

        assertThatThrownBy(() -> new GeminiTextGenerationAdapter(model).generate("s", "u"))
                .isInstanceOf(AnswerGenerationException.class)
                .hasMessage("RAG answer generation failed: PROVIDER_FAILURE")
                .hasNoCause();
    }

    private ChatResponse response(String text) {
        var response = new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
        return response;
    }
}
