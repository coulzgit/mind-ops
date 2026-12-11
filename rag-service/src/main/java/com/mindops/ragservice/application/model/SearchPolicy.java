package com.mindops.ragservice.application.model;

public record SearchPolicy(int maxResults, int maxQueryCodePoints, boolean syntheticCloudQueriesEnabled) {
    public static final int ABSOLUTE_MAX_RESULTS = 5;
    public static final int ABSOLUTE_MAX_QUERY_CODE_POINTS = 1000;

    public SearchPolicy {
        if (maxResults < 1 || maxResults > ABSOLUTE_MAX_RESULTS) {
            throw new IllegalArgumentException("Search result limit must be between 1 and 5");
        }
        if (maxQueryCodePoints < 1 || maxQueryCodePoints > ABSOLUTE_MAX_QUERY_CODE_POINTS) {
            throw new IllegalArgumentException("Search query limit must be between 1 and 1000 code points");
        }
    }
}
