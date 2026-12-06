package com.logops.logservice.application.model;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketProposalStatus;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class LogReadModels {
    private LogReadModels() {
    }

    public record Scope(Set<String> environments, Set<String> services) {
        public Scope {
            environments = Set.copyOf(environments);
            services = Set.copyOf(services);
            if (environments.isEmpty() || services.isEmpty()) {
                throw new IllegalArgumentException("Both scope dimensions are required");
            }
        }
    }

    public record Event(UUID id, Instant occurredAt, LogLevel level) {
    }

    public record Analysis(LogLevel level, IncidentFamily family, IncidentSeverity severity) {
    }

    public record Proposal(UUID id, Instant createdAt, IncidentFamily family,
                           IncidentSeverity severity, TicketProposalStatus status) {
    }

    public record Detail(Event event, Analysis analysis, Proposal proposal) {
    }

    public record Page(List<Event> items, int page, int size, long totalElements) {
        public Page {
            items = List.copyOf(items);
        }
    }
}
