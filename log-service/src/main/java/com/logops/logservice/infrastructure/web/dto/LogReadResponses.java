package com.logops.logservice.infrastructure.web.dto;

import com.logops.logservice.application.model.LogReadModels;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketProposalStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LogReadResponses {
    private LogReadResponses() {
    }

    public record Event(UUID id, Instant occurredAt, LogLevel level) {
        static Event from(LogReadModels.Event event) {
            return new Event(event.id(), event.occurredAt(), event.level());
        }
    }

    public record Analysis(LogLevel level, IncidentFamily family, IncidentSeverity severity) {
        static Analysis from(LogReadModels.Analysis analysis) {
            return analysis == null ? null : new Analysis(analysis.level(), analysis.family(), analysis.severity());
        }
    }

    public record Proposal(UUID id, Instant createdAt, IncidentFamily family,
                           IncidentSeverity severity, TicketProposalStatus status) {
        static Proposal from(LogReadModels.Proposal proposal) {
            return proposal == null ? null : new Proposal(proposal.id(), proposal.createdAt(),
                    proposal.family(), proposal.severity(), proposal.status());
        }
    }

    public record Detail(Event event, Analysis analysis, Proposal proposal) {
        public static Detail from(LogReadModels.Detail detail) {
            return new Detail(Event.from(detail.event()), Analysis.from(detail.analysis()),
                    Proposal.from(detail.proposal()));
        }
    }

    public record Page(List<Event> items, int page, int size, long totalElements) {
        public static Page from(LogReadModels.Page page) {
            return new Page(page.items().stream().map(Event::from).toList(),
                    page.page(), page.size(), page.totalElements());
        }
    }
}
