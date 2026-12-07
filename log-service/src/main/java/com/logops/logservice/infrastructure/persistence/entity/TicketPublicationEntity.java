package com.logops.logservice.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "log_ticket_publications")
@IdClass(TicketPublicationId.class)
public class TicketPublicationEntity {
    @Id
    @Column(nullable = false, length = 64)
    private String provider;

    @Id
    @Column(nullable = false, length = 320)
    private String destination;

    @Id
    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(nullable = false, length = 64, unique = true)
    private String marker;

    @Column(name = "external_reference", length = 128)
    private String externalReference;

    protected TicketPublicationEntity() { }

    public String getMarker() { return marker; }

    public String getExternalReference() { return externalReference; }
}
