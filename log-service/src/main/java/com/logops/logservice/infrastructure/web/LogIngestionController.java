package com.logops.logservice.infrastructure.web;

import com.logops.logservice.application.usecase.IngestLogEventUseCase;
import com.logops.logservice.infrastructure.collector.LogCollectionException;
import com.logops.logservice.infrastructure.collector.LogCollectorProperties;
import com.logops.logservice.infrastructure.collector.LogEventMapper;
import com.logops.logservice.infrastructure.collector.RawLogRecord;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/logs")
public class LogIngestionController {
    private final LogCollectorProperties properties;
    private final LogEventMapper mapper;
    private final IngestLogEventUseCase useCase;

    public LogIngestionController(
            LogCollectorProperties properties,
            LogEventMapper mapper,
            IngestLogEventUseCase useCase) {
        this.properties = properties;
        this.mapper = mapper;
        this.useCase = useCase;
    }

    @PostMapping("/collect")
    public ResponseEntity<LogIngestionResponse> collect(
            @RequestBody(required = false) RawLogRecord record) {
        if (!properties.isEnabled()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new LogIngestionResponse(
                            null,
                            "log collector is unavailable"));
        }
        try {
            var event = useCase.ingest(mapper.map(record));
            return ResponseEntity.accepted()
                    .body(new LogIngestionResponse(
                            event.id().value().toString(),
                            null));
        } catch (LogCollectionException exception) {
            return ResponseEntity.badRequest()
                    .body(new LogIngestionResponse(
                            null,
                            exception.getMessage()));
        }
    }
}
