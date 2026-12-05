package com.logops.logservice.infrastructure.web;

import com.logops.logservice.application.port.in.IngestLogEventPort;
import com.logops.logservice.infrastructure.collector.LogCollectionException;
import com.logops.logservice.infrastructure.collector.LogCollectorProperties;
import com.logops.logservice.infrastructure.collector.LogEventMapper;
import com.logops.logservice.infrastructure.collector.RawLogRecord;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    private final IngestLogEventPort useCase;

    public LogIngestionController(
            LogCollectorProperties properties,
            LogEventMapper mapper,
            IngestLogEventPort useCase) {
        this.properties = properties;
        this.mapper = mapper;
        this.useCase = useCase;
    }

    @PostMapping("/collect")
    @Operation(summary = "Collecter un événement de log",
            description = "Valide, normalise et persiste un événement de log.")
    @ApiResponse(responseCode = "202", description = "Événement accepté",
            content = @Content(schema = @Schema(implementation = LogIngestionResponse.class)))
    @ApiResponse(responseCode = "400", description = "Corps JSON ou événement invalide")
    @ApiResponse(responseCode = "503", description = "Collecteur désactivé",
            content = @Content(schema = @Schema(implementation = LogIngestionResponse.class)))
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
