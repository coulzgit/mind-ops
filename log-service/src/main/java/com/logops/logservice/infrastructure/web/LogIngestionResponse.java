package com.logops.logservice.infrastructure.web;

public record LogIngestionResponse(
        String eventId,
        String error) {
}
