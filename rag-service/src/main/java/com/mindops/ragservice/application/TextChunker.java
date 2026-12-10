package com.mindops.ragservice.application;

import java.util.ArrayList;
import java.util.List;

public final class TextChunker {
    public record Chunk(String text, int start, int end) {}

    /** Approved upper bound, in Unicode code points. */
    public static final int MAX_LENGTH = 1000;

    private final int maximum;

    public TextChunker(int maximum) {
        if (maximum < 1 || maximum > MAX_LENGTH) {
            throw new IllegalArgumentException("Chunk maximum must be between 1 and " + MAX_LENGTH);
        }
        this.maximum = maximum;
    }

    public List<Chunk> split(String text) {
        List<Chunk> chunks = new ArrayList<>();
        int[] points = text.codePoints().toArray();
        int start = 0;
        while (start < points.length) {
            int end = Math.min(points.length, start + maximum);
            if (end < points.length) {
                end = preferredBoundary(points, start, end);
            }
            chunks.add(new Chunk(new String(points, start, end - start), start, end));
            start = end;
        }
        return List.copyOf(chunks);
    }

    private int preferredBoundary(int[] points, int start, int end) {
        int whitespace = -1;
        for (int i = end - 1; i >= start; i--) {
            if (points[i] == '\n') {
                return i + 1;
            }
            if (whitespace < 0 && Character.isWhitespace(points[i])) {
                whitespace = i + 1;
            }
        }
        return whitespace > start ? whitespace : end;
    }
}
