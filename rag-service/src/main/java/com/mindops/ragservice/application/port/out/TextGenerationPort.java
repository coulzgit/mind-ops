package com.mindops.ragservice.application.port.out;

public interface TextGenerationPort {
    String generate(String systemInstruction, String userPrompt);
}
