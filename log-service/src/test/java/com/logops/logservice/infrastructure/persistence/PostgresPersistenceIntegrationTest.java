package com.logops.logservice.infrastructure.persistence;

import com.logops.logservice.application.port.out.IncidentTicketProposalRepository;
import com.logops.logservice.application.port.out.LogAnalysisRepository;
import com.logops.logservice.application.port.out.LogEventRepository;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.IncidentTicketProposalId;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.LogSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
        classes = PostgresPersistenceIntegrationTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class PostgresPersistenceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @Autowired
    private LogEventRepository logEventRepository;

    @Autowired
    private LogAnalysisRepository logAnalysisRepository;

    @Autowired
    private IncidentTicketProposalRepository proposalRepository;

    @Test
    void migrationsRestoreEventAnalysisAndProposalLinks() {
        LogEvent event = event();
        LogEvent savedEvent = logEventRepository.save(event);
        assertEquals(savedEvent.id(), event.id());

        LogAnalysis savedAnalysis = logAnalysisRepository.save(
                new LogAnalysis(
                        event.id(),
                        LogLevel.ERROR,
                        IncidentFamily.APPLICATION,
                        IncidentSeverity.HIGH));
        assertEquals(event.id(), savedAnalysis.eventId());

        IncidentTicketProposal proposal = proposal(event);
        IncidentTicketProposal savedProposal = proposalRepository.save(proposal);

        assertTrue(logEventRepository.findById(event.id()).isPresent());
        assertEquals(IncidentFamily.APPLICATION,
                logAnalysisRepository.findByEventId(event.id())
                        .orElseThrow().family());
        assertEquals(savedProposal.id(),
                proposalRepository.findById(proposal.id()).orElseThrow().id());
        assertEquals(savedProposal.id(),
                proposalRepository.findByEventId(event.id()).orElseThrow().id());
    }

    @Test
    void rejectsInvalidWriteWithoutDatabaseRecord() {
        assertThrows(IllegalArgumentException.class,
                () -> logEventRepository.save(null));
        assertThrows(IllegalArgumentException.class,
                () -> logAnalysisRepository.save(null));
        assertThrows(IllegalArgumentException.class,
                () -> proposalRepository.save(null));
    }

    private LogEvent event() {
        return new LogEvent(
                LogEventId.newId(),
                new LogSource("postgres-test"),
                new LogEnvironment("test"),
                Instant.parse("2026-12-04T12:00:00Z"),
                LogLevel.ERROR,
                "api",
                Optional.of("trace-123"),
                "Payment failed",
                Optional.of("IllegalStateException"),
                Map.of("host", "test-host"));
    }

    private IncidentTicketProposal proposal(LogEvent event) {
        return new IncidentTicketProposal(
                IncidentTicketProposalId.newId(),
                event.id(),
                "Investigate application incident",
                List.of("event=" + event.id().value(), "message=" + event.message()),
                IncidentSeverity.HIGH,
                "Validate the application logs",
                IncidentFamily.APPLICATION,
                TicketProposalStatus.PROPOSED,
                Instant.parse("2026-12-04T12:05:00Z"));
    }

    @SpringBootApplication(scanBasePackages = "com.logops.logservice")
    @EntityScan(basePackages =
            "com.logops.logservice.infrastructure.persistence.entity")
    @EnableJpaRepositories(basePackages =
            "com.logops.logservice.infrastructure.persistence.repository")
    static class TestApplication {
    }
}
