package com.logops.logservice.infrastructure.web;

import com.logops.logservice.application.port.in.IngestLogEventPort;
import com.logops.logservice.application.port.out.LogEventRepositoryPort;
import com.logops.logservice.application.usecase.IngestLogEventUseCase;
import com.logops.logservice.infrastructure.collector.LogCollectorProperties;
import com.logops.logservice.infrastructure.collector.LogEventMapper;
import com.logops.logservice.infrastructure.collector.RawLogRecord;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LogIngestionControllerTest {

    @Test
    void acceptsValidRecord() {
        LogCollectorProperties properties = new LogCollectorProperties();
        LogIngestionController controller = controller(properties);
        RawLogRecord record = validRecord();

        ResponseEntity<LogIngestionResponse> response = controller.collect(record);

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().eventId());
        assertEquals(null, response.getBody().error());
    }

    @Test
    void rejectsInvalidRecordWithBadRequest() {
        LogCollectorProperties properties = new LogCollectorProperties();
        LogIngestionController controller = controller(properties);

        ResponseEntity<LogIngestionResponse> response =
                controller.collect(new RawLogRecord(
                        null, "test", "2026-12-04T12:00:00Z",
                        "INFO", "api", null, "started", null, Map.of()));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().error().contains("source"));
    }

    @Test
    void reportsUnavailableCollector() {
        LogCollectorProperties properties = new LogCollectorProperties();
        properties.setEnabled(false);
        LogIngestionController controller = controller(properties);

        ResponseEntity<LogIngestionResponse> response =
                controller.collect(validRecord());

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertTrue(response.getBody().error().contains("unavailable"));
    }

    @Test
    void delegatesToInboundPort() {
        IngestLogEventPort port = Mockito.mock(IngestLogEventPort.class);
        when(port.ingest(any())).thenAnswer(invocation -> invocation.getArgument(0));
        LogIngestionController controller = new LogIngestionController(
                new LogCollectorProperties(), new LogEventMapper(), port);

        assertEquals(HttpStatus.ACCEPTED, controller.collect(validRecord()).getStatusCode());
        verify(port).ingest(any());
    }

    private LogIngestionController controller(LogCollectorProperties properties) {
        LogEventRepositoryPort repository = Mockito.mock(LogEventRepositoryPort.class);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        return new LogIngestionController(
                properties,
                new LogEventMapper(),
                new IngestLogEventUseCase(repository));
    }

    private RawLogRecord validRecord() {
        return new RawLogRecord(
                "server", "test", "2026-12-04T12:00:00Z",
                "INFO", "api", "trace-123", "started", null, Map.of());
    }
}
