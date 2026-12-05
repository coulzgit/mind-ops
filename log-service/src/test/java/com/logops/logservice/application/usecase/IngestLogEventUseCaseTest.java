package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.out.LogEventRepositoryPort;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.LogSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IngestLogEventUseCaseTest {

    @Test
    void persistsEventThroughRepository() {
        LogEventRepositoryPort repository = mock(LogEventRepositoryPort.class);
        LogEvent event = new LogEvent(
                LogEventId.newId(),
                new LogSource("test"),
                new LogEnvironment("test"),
                Instant.parse("2026-12-05T12:00:00Z"),
                LogLevel.ERROR,
                "api",
                Optional.empty(),
                "failure",
                Optional.empty(),
                Map.of());
        when(repository.save(event)).thenReturn(event);

        LogEvent saved = new IngestLogEventUseCase(repository).ingest(event);

        assertEquals(event, saved);
        verify(repository).save(event);
    }

    @Test
    void rejectsNullEventWithoutCallingRepository() {
        LogEventRepositoryPort repository = mock(LogEventRepositoryPort.class);

        assertThrows(IllegalArgumentException.class,
                () -> new IngestLogEventUseCase(repository).ingest(null));
        verifyNoInteractions(repository);
    }
}
