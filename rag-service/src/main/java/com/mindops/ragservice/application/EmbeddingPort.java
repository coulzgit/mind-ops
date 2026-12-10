package com.mindops.ragservice.application;

public interface EmbeddingPort {
    float[] embed(String text);
}
