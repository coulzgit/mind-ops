package com.logops.logservice.infrastructure.persistence.entity;

import com.logops.logservice.domain.enums.LogLevel;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "log_events")
public class LogEventEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "source", nullable = false, length = 255)
    private String source;

    @Column(name = "environment", nullable = false, length = 255)
    private String environment;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "level", nullable = false, length = 20)
    private LogLevel level;

    @Column(name = "service", nullable = false, length = 255)
    private String service;

    @Column(name = "correlation_id", length = 255)
    private String correlationId;

    @Column(name = "message", nullable = false, columnDefinition = "text")
    private String message;

    @Column(name = "stack_trace", columnDefinition = "text")
    private String stackTrace;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "log_event_metadata",
            joinColumns = @JoinColumn(name = "event_id"))
    @MapKeyColumn(name = "metadata_key", length = 255)
    @Column(name = "metadata_value", nullable = false, length = 1024)
    private Map<String, String> metadata = new HashMap<>();

    protected LogEventEntity() {
    }

    public LogEventEntity(
            UUID id,
            String source,
            String environment,
            Instant occurredAt,
            LogLevel level,
            String service,
            String correlationId,
            String message,
            String stackTrace,
            Map<String, String> metadata) {
        this.id = id;
        this.source = source;
        this.environment = environment;
        this.occurredAt = occurredAt;
        this.level = level;
        this.service = service;
        this.correlationId = correlationId;
        this.message = message;
        this.stackTrace = stackTrace;
        this.metadata = new HashMap<>(metadata);
    }

    public UUID getId() {
        return id;
    }

    public String getSource() {
        return source;
    }

    public String getEnvironment() {
        return environment;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public LogLevel getLevel() {
        return level;
    }

    public String getService() {
        return service;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public String getMessage() {
        return message;
    }

    public String getStackTrace() {
        return stackTrace;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }
}
