package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.out.LogAnalysisRepositoryPort;
import com.logops.logservice.application.port.out.LogClassificationException;
import com.logops.logservice.application.port.out.LogClassifierPort;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.LogSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyzeLogUseCaseTest {

    @Mock
    private LogClassifierPort classifier;

    @Mock
    private LogAnalysisRepositoryPort repository;

    @Test
    void returnsClassifierResultForEvent() {
        LogEvent event = event("Connection refused");
        LogAnalysis expected = new LogAnalysis(
                event.id(), LogLevel.ERROR, IncidentFamily.CONNECTION, IncidentSeverity.HIGH);
        when(classifier.classify(event)).thenReturn(expected);
        when(repository.save(expected)).thenReturn(expected);

        LogAnalysis result = new AnalyzeLogUseCase(classifier, repository).analyze(event);

        assertSame(expected, result);
        verify(classifier).classify(event);
        verify(repository).save(expected);
    }

    @Test
    void rejectsNullEventWithoutCallingClassifier() {
        assertThrows(IllegalArgumentException.class,
                () -> new AnalyzeLogUseCase(classifier, repository).analyze(null));
        verifyNoInteractions(classifier, repository);
    }

    @Test
    void propagatesClassifierFailure() {
        LogEvent event = event("Database failure");
        LogClassificationException failure = new LogClassificationException("classifier unavailable");
        when(classifier.classify(event)).thenThrow(failure);

        LogClassificationException thrown = assertThrows(
                LogClassificationException.class,
                () -> new AnalyzeLogUseCase(classifier, repository).analyze(event));

        assertEquals("classifier unavailable", thrown.getMessage());
        verify(classifier).classify(event);
        verifyNoInteractions(repository);
    }

    private LogEvent event(String message) {
        return new LogEvent(
                LogEventId.newId(),
                new LogSource("server"),
                new LogEnvironment("test"),
                Instant.parse("2026-12-04T10:00:00Z"),
                LogLevel.ERROR,
                "api",
                Optional.empty(),
                message,
                Optional.empty(),
                Map.of());
    }
}
