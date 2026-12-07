package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.domain.enums.IncidentSeverity;

import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class JiraCloudSettings {
    private final URI instance;
    private final String project;
    private final String issueType;
    private final String highPriority;
    private final String criticalPriority;
    private final Duration timeout;
    private final Map<String, String> customFields;

    public JiraCloudSettings(URI instance, String project, String issueType,
            String highPriority, String criticalPriority, Duration timeout,
            boolean policyApproved, boolean mappingApproved, boolean redactionApproved) {
        this(instance, project, issueType, highPriority, criticalPriority, timeout,
                policyApproved, mappingApproved, redactionApproved, Map.of());
    }

    public JiraCloudSettings(URI instance, String project, String issueType,
            String highPriority, String criticalPriority, Duration timeout,
            boolean policyApproved, boolean mappingApproved, boolean redactionApproved,
            Map<String, String> customFields) {
        Objects.requireNonNull(instance, "instance");
        String host = instance.getHost();
        if (!"https".equalsIgnoreCase(instance.getScheme()) || host == null
                || !host.toLowerCase(Locale.ROOT).endsWith(".atlassian.net")
                || instance.getUserInfo() != null || instance.getQuery() != null
                || instance.getFragment() != null || (instance.getPort() != -1 && instance.getPort() != 443)
                || !(instance.getPath().isEmpty() || instance.getPath().equals("/"))) {
            throw new IllegalArgumentException("A Jira Cloud HTTPS instance is required");
        }
        if (!policyApproved || !mappingApproved || !redactionApproved) {
            throw new IllegalArgumentException("Publication policy, mapping and redaction must be approved");
        }
        this.instance = URI.create("https://" + host.toLowerCase(Locale.ROOT));
        this.project = required(project, "[A-Z][A-Z0-9_]{1,63}", "project");
        this.issueType = required(issueType, "[0-9]{1,20}", "issue type ID");
        this.highPriority = required(highPriority, "[0-9]{1,20}", "HIGH priority ID");
        this.criticalPriority = required(criticalPriority, "[0-9]{1,20}", "CRITICAL priority ID");
        if (timeout == null || timeout.isNegative() || timeout.compareTo(Duration.ofMillis(1)) < 0
                || timeout.compareTo(Duration.ofMinutes(2)) > 0) {
            throw new IllegalArgumentException("Timeout must be between 1 ms and 2 minutes");
        }
        this.timeout = timeout;
        Objects.requireNonNull(customFields, "customFields");
        if (customFields.size() > 32) {
            throw new IllegalArgumentException("Too many approved custom fields");
        }
        customFields.forEach((key, value) -> {
            if (key == null || !key.matches("customfield_[0-9]{1,20}")
                    || value == null || value.isBlank() || value.length() > 255) {
                throw new IllegalArgumentException("Invalid approved custom field");
            }
        });
        this.customFields = Map.copyOf(customFields);
    }

    private static String required(String value, String pattern, String name) {
        if (value == null || !value.matches(pattern)) {
            throw new IllegalArgumentException("Invalid " + name);
        }
        return value;
    }

    URI instance() { return instance; }
    String project() { return project; }
    String issueType() { return issueType; }
    Duration timeout() { return timeout; }
    Map<String, String> customFields() { return customFields; }

    String priority(IncidentSeverity severity) {
        return switch (severity) {
            case HIGH -> highPriority;
            case CRITICAL -> criticalPriority;
            default -> throw new IllegalArgumentException("Severity is not eligible for publication");
        };
    }
}
