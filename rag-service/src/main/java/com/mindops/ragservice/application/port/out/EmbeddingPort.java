package com.mindops.ragservice.application.port.out;

public interface EmbeddingPort {
    float[] embed(String text);

    default float[] embedQuery(String text) {
        return embed(text);
    }
}
