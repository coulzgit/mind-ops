package com.logops.logservice.infrastructure.persistence;

import com.logops.logservice.application.port.in.AnalyzeLogPort;
import com.logops.logservice.application.port.in.IngestLogEventPort;
import com.logops.logservice.application.port.in.PrepareIncidentTicketPort;
import com.logops.logservice.application.port.out.BacklogTicketPublisherPort;
import com.logops.logservice.application.port.out.IncidentTicketProposalRepositoryPort;
import com.logops.logservice.application.port.out.LogAnalysisRepositoryPort;
import com.logops.logservice.application.port.out.LogEventRepositoryPort;
import com.logops.logservice.application.usecase.PrepareIncidentTicketUseCase;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketPreparationStatus;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.LogSource;
import com.logops.logservice.domain.model.TicketPublication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@EnabledIfEnvironmentVariable(
        named = "MINDOPS_TEST_POSTGRES_URL",
        matches = ".+")
@SpringBootTest(
        classes = PostgresPersistenceIntegrationTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class PostgresPersistenceIntegrationTest {

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> System.getenv("MINDOPS_TEST_POSTGRES_URL"));
        registry.add("spring.datasource.username",
                () -> System.getenv("MINDOPS_TEST_POSTGRES_USERNAME"));
        registry.add("spring.datasource.password",
                () -> System.getenv("MINDOPS_TEST_POSTGRES_PASSWORD"));
        registry.add("spring.flyway.user",
                () -> System.getenv("MINDOPS_TEST_POSTGRES_FLYWAY_USERNAME"));
        registry.add("spring.flyway.password",
                () -> System.getenv("MINDOPS_TEST_POSTGRES_FLYWAY_PASSWORD"));
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @Autowired
    private LogEventRepositoryPort logEventRepository;

    @Autowired
    private LogAnalysisRepositoryPort logAnalysisRepository;

    @Autowired
    private IncidentTicketProposalRepositoryPort proposalRepository;

    @Autowired
    private IngestLogEventPort ingestLogEvent;

    @Autowired
    private AnalyzeLogPort analyzeLog;

    @Test
    void migrationsRestoreEventAnalysisAndProposalLinks() {
        LogEvent event = event();
        LogEvent savedEvent = ingestLogEvent.ingest(event);
        assertEquals(event, savedEvent);

        LogAnalysis analysis = analyzeLog.analyze(event);

        BacklogTicketPublisherPort publisher = new BacklogTicketPublisherPort() {
            @Override
            public Optional<TicketPublication> findPublished(LogEventId eventId) {
                return Optional.empty();
            }

            @Override
            public TicketPublication publish(IncidentTicketProposal proposal) {
                return new TicketPublication("TEST-123");
            }
        };
        PrepareIncidentTicketPort prepareTicket =
                new PrepareIncidentTicketUseCase(publisher, proposalRepository);
        PrepareIncidentTicketPort.TicketPreparationResult ticketResult =
                prepareTicket.prepare(event, analysis);
        assertEquals(TicketPreparationStatus.PUBLISHED, ticketResult.status());
        IncidentTicketProposal proposal = ticketResult.proposal();

        assertEquals(event, logEventRepository.findById(event.id()).orElseThrow());
        assertEquals(analysis,
                logAnalysisRepository.findByEventId(event.id()).orElseThrow());
        IncidentTicketProposal persistedProposal =
                proposalRepository.findById(proposal.id()).orElseThrow();
        assertEquals(normalizedProposal(proposal), persistedProposal);
        assertEquals(persistedProposal,
                proposalRepository.findByEventId(event.id()).orElseThrow());
    }

    @Test
    void rejectsInvalidWriteWithoutDatabaseRecord() {
        assertThrows(InvalidDataAccessApiUsageException.class,
                () -> logEventRepository.save(null));
        assertThrows(InvalidDataAccessApiUsageException.class,
                () -> logAnalysisRepository.save(null));
        assertThrows(InvalidDataAccessApiUsageException.class,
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

    private IncidentTicketProposal normalizedProposal(IncidentTicketProposal proposal) {
        return new IncidentTicketProposal(
                proposal.id(),
                proposal.eventId(),
                proposal.summary(),
                proposal.evidence(),
                proposal.severity(),
                proposal.recommendation(),
                proposal.family(),
                proposal.status(),
                proposal.createdAt().plusNanos(500).truncatedTo(ChronoUnit.MICROS));
    }

    @SpringBootApplication(scanBasePackages = "com.logops.logservice")
    @EntityScan(basePackages =
            "com.logops.logservice.infrastructure.persistence.entity")
    @EnableJpaRepositories(basePackages =
            "com.logops.logservice.infrastructure.persistence.repository")
    static class TestApplication {
    }
}
