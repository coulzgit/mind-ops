package com.logops.logservice.infrastructure.persistence.entity;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "log_ticket_proposals")
public class IncidentTicketProposalEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "summary", nullable = false, length = 1024)
    private String summary;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "log_ticket_proposal_evidence",
            joinColumns = @JoinColumn(name = "proposal_id"))
    @OrderColumn(name = "evidence_order")
    @Column(name = "evidence", nullable = false, columnDefinition = "text")
    private List<String> evidence = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private IncidentSeverity severity;

    @Column(name = "recommendation", nullable = false, columnDefinition = "text")
    private String recommendation;

    @Enumerated(EnumType.STRING)
    @Column(name = "family", nullable = false, length = 20)
    private IncidentFamily family;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TicketProposalStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected IncidentTicketProposalEntity() {
    }

    public IncidentTicketProposalEntity(
            UUID id,
            UUID eventId,
            String summary,
            List<String> evidence,
            IncidentSeverity severity,
            String recommendation,
            IncidentFamily family,
            TicketProposalStatus status,
            Instant createdAt) {
        this.id = id;
        this.eventId = eventId;
        this.summary = summary;
        this.evidence = new ArrayList<>(evidence);
        this.severity = severity;
        this.recommendation = recommendation;
        this.family = family;
        this.status = status;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getSummary() {
        return summary;
    }

    public List<String> getEvidence() {
        return evidence;
    }

    public IncidentSeverity getSeverity() {
        return severity;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public IncidentFamily getFamily() {
        return family;
    }

    public TicketProposalStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
