package com.logops.logservice.infrastructure.collector;

import java.util.Map;

public record RawLogRecord(
        String source,
        String environment,
        String occurredAt,
        String level,
        String service,
        String correlationId,
        String message,
        String stackTrace,
        Map<String, String> metadata) {
}
