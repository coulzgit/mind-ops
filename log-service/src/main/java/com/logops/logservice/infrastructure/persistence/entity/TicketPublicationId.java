package com.logops.logservice.infrastructure.persistence.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

public class TicketPublicationId implements Serializable {
    private String provider;
    private String destination;
    private UUID eventId;

    public TicketPublicationId() { }

    public TicketPublicationId(String provider, String destination, UUID eventId) {
        this.provider = provider;
        this.destination = destination;
        this.eventId = eventId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TicketPublicationId id)) return false;
        return Objects.equals(provider, id.provider) && Objects.equals(destination, id.destination)
                && Objects.equals(eventId, id.eventId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(provider, destination, eventId);
    }
}
