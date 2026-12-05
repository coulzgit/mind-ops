package com.logops.logservice.infrastructure.persistence.entity;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "log_analyses")
public class LogAnalysisEntity {
    @Id
    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "level", nullable = false, length = 20)
    private LogLevel level;

    @Enumerated(EnumType.STRING)
    @Column(name = "family", nullable = false, length = 20)
    private IncidentFamily family;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private IncidentSeverity severity;

    protected LogAnalysisEntity() {
    }

    public LogAnalysisEntity(
            UUID eventId,
            LogLevel level,
            IncidentFamily family,
            IncidentSeverity severity) {
        this.eventId = eventId;
        this.level = level;
        this.family = family;
        this.severity = severity;
    }

    public UUID getEventId() {
        return eventId;
    }

    public LogLevel getLevel() {
        return level;
    }

    public IncidentFamily getFamily() {
        return family;
    }

    public IncidentSeverity getSeverity() {
        return severity;
    }
}
