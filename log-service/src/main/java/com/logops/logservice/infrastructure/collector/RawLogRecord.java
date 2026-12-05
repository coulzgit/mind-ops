package com.logops.logservice.infrastructure.collector;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

public record RawLogRecord(
        @Schema(description = "Source du log, non vide", requiredMode = Schema.RequiredMode.REQUIRED)
        String source,
        @Schema(description = "Environnement, non vide", requiredMode = Schema.RequiredMode.REQUIRED)
        String environment,
        @Schema(description = "Instant ISO-8601", example = "2026-12-04T12:00:00Z",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String occurredAt,
        @Schema(description = "TRACE, DEBUG, INFO, WARN, ERROR ou FATAL, sans distinction de casse",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String level,
        @Schema(description = "Service émetteur, non vide", requiredMode = Schema.RequiredMode.REQUIRED)
        String service,
        String correlationId,
        @Schema(description = "Message, non vide", requiredMode = Schema.RequiredMode.REQUIRED)
        String message,
        String stackTrace,
        Map<String, String> metadata) {
}
