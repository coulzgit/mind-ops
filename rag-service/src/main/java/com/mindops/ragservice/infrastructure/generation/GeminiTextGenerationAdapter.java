package com.mindops.ragservice.infrastructure.generation;

import com.mindops.ragservice.application.exception.AnswerGenerationException;
import com.mindops.ragservice.application.exception.AnswerGenerationException.Reason;
import com.mindops.ragservice.application.port.out.TextGenerationPort;
import java.util.List;
import java.util.Objects;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions.ToolChoice;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions.ToolChoice.Mode;

public final class GeminiTextGenerationAdapter implements TextGenerationPort {
    private static final GoogleGenAiChatOptions NO_TOOLS = GoogleGenAiChatOptions.builder()
            .toolCallbacks(List.of())
            .toolChoice(new ToolChoice(Mode.NONE, List.of()))
            .googleSearchRetrieval(false)
            .includeServerSideToolInvocations(false)
            .build();
    private final ChatModel model;

    public GeminiTextGenerationAdapter(ChatModel model) {
        this.model = Objects.requireNonNull(model);
    }

    @Override
    public String generate(String systemInstruction, String userPrompt) {
        try {
            ChatResponse response = model.call(new Prompt(List.of(
                    new SystemMessage(systemInstruction), new UserMessage(userPrompt)), NO_TOOLS));
            if (response == null || response.hasToolCalls() || response.getResult() == null) {
                throw new AnswerGenerationException(Reason.INVALID_RESPONSE);
            }
            String text = response.getResult().getOutput().getText();
            if (text == null || text.isBlank()) {
                throw new AnswerGenerationException(Reason.INVALID_RESPONSE);
            }
            return text;
        } catch (AnswerGenerationException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new AnswerGenerationException(Reason.PROVIDER_FAILURE);
        }
    }
}
