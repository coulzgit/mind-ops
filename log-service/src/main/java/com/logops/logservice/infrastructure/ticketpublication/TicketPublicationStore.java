package com.logops.logservice.infrastructure.ticketpublication;

import java.util.Optional;
import java.util.UUID;

public interface TicketPublicationStore {
    record Reservation(String marker, String externalReference) { }

    boolean reserve(UUID eventId, String marker);

    Optional<Reservation> find(UUID eventId);

    void complete(UUID eventId, String marker, String externalReference);
}
