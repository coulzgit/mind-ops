package com.logops.logservice.infrastructure.jira;

import java.util.Optional;
import java.util.UUID;

interface JiraPublicationStore {
    record Reservation(String marker, String issueKey) { }

    boolean reserve(UUID eventId, String marker);

    Optional<Reservation> find(UUID eventId);

    void complete(UUID eventId, String marker, String issueKey);
}
