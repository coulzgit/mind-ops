package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.domain.enums.IncidentSeverity;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

final class JiraCloudPayload {
    private final JsonMapper json;
    private final JiraCloudSettings settings;

    JiraCloudPayload(JsonMapper json, JiraCloudSettings settings) {
        this.json = json;
        this.settings = settings;
    }

    String create(String marker, IncidentSeverity severity) {
        var paragraph = Map.of("type", "paragraph", "content", List.of(
                Map.of("type", "text", "text",
                        "Investigate the incident using authorized internal tools.")));
        var description = Map.of("type", "doc", "version", 1, "content", List.of(paragraph));
        var fields = new HashMap<String, Object>(Map.of(
                "project", Map.of("key", settings.project()),
                "issuetype", Map.of("id", settings.issueType()),
                "summary", "Mind Ops incident - " + severity.name(),
                "priority", Map.of("id", settings.priority(severity)),
                "description", description,
                "labels", List.of(marker)));
        fields.putAll(settings.customFields());
        return json.writeValueAsString(Map.of("fields", fields));
    }
}
