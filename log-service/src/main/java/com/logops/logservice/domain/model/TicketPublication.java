package com.logops.logservice.domain.model;

public record TicketPublication(String reference) {
    public TicketPublication {
        if (reference == null) {
            throw new IllegalArgumentException("reference is required");
        }
        if (reference.isBlank()) {
            throw new IllegalArgumentException("reference is required");
        }
    }
}
