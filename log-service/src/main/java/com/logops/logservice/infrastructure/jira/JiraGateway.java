package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.domain.enums.IncidentSeverity;

import java.util.Optional;

interface JiraGateway {
    String create(String marker, IncidentSeverity severity);

    Optional<String> findByMarker(String marker);
}
