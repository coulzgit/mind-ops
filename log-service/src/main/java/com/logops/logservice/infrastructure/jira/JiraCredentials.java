package com.logops.logservice.infrastructure.jira;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class JiraCredentials {
    private final String authorization;

    public JiraCredentials(String email, String token) {
        if (email == null || email.isBlank() || email.indexOf(':') >= 0
                || token == null || token.isBlank()) {
            throw new IllegalArgumentException("Jira service account and API token are required");
        }
        authorization = "Basic " + Base64.getEncoder().encodeToString(
                (email + ":" + token).getBytes(StandardCharsets.UTF_8));
    }

    String authorization() {
        return authorization;
    }
}
