package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.application.port.out.TicketPublicationUncertainException;
import com.logops.logservice.application.usecase.PrepareIncidentTicketUseCase;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketPreparationStatus;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogSource;
import com.logops.logservice.infrastructure.persistence.adapter.JpaIncidentTicketProposalRepository;
import com.logops.logservice.infrastructure.persistence.adapter.JpaTicketPublicationStore;
import com.logops.logservice.infrastructure.persistence.repository.SpringDataIncidentTicketProposalRepository;
import com.logops.logservice.infrastructure.persistence.repository.TicketPublicationJpaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.Mockito.*;

@EnabledIfEnvironmentVariable(named = "MINDOPS_JIRA_TEST_POSTGRES_URL", matches = ".+")
@SpringBootTest(classes = PostgresJiraPublicationTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class PostgresJiraRecoveryTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transactions;
    @Autowired private TicketPublicationJpaRepository publications;
    @Autowired private SpringDataIncidentTicketProposalRepository proposals;

    private final LogEvent event = LogEvent.create(new LogSource("test"), new LogEnvironment("test"),
            Instant.parse("2026-12-04T12:00:00Z"), LogLevel.ERROR, "api", null, "error", null, Map.of());
    private final LogAnalysis analysis = new LogAnalysis(event.id(), LogLevel.ERROR,
            IncidentFamily.APPLICATION, IncidentSeverity.HIGH);
    private final JiraGateway gateway = mock(JiraGateway.class);
    private JpaIncidentTicketProposalRepository proposalStore;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("MINDOPS_JIRA_TEST_POSTGRES_URL"));
        registry.add("spring.datasource.username", () -> System.getenv("MINDOPS_JIRA_TEST_POSTGRES_USERNAME"));
        registry.add("spring.datasource.password", () -> System.getenv("MINDOPS_JIRA_TEST_POSTGRES_PASSWORD"));
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @BeforeEach
    void setUp() {
        jdbc.update("INSERT INTO log_events (id, source, environment, occurred_at, level, service, message) "
                        + "VALUES (?, 'test', 'test', ?, 'ERROR', 'api', 'error')",
                event.id().value(), java.sql.Timestamp.from(event.occurredAt()));
        proposalStore = new JpaIncidentTicketProposalRepository(proposals);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM log_ticket_publications WHERE event_id = ?", event.id().value());
        jdbc.update("DELETE FROM log_events WHERE id = ?", event.id().value());
    }

    @Test
    void timeoutThenInconclusiveAndSuccessfulReconciliationUpdatesPersistedStatus() {
        when(gateway.create(anyString(), eq(IncidentSeverity.HIGH)))
                .thenThrow(new TicketPublicationException("timeout"));
        when(gateway.findByMarker(anyString())).thenReturn(Optional.empty(), Optional.of("TEST-42"));
        var useCase = useCase(publications);

        assertThrows(TicketPublicationUncertainException.class, () -> useCase.prepare(event, analysis));
        assertStatus(TicketProposalStatus.PUBLICATION_UNCERTAIN);
        assertThrows(TicketPublicationUncertainException.class, () -> useCase.prepare(event, analysis));
        assertStatus(TicketProposalStatus.PUBLICATION_UNCERTAIN);
        assertEquals(TicketPreparationStatus.ALREADY_PUBLISHED, useCase.prepare(event, analysis).status());
        assertStatus(TicketProposalStatus.PUBLISHED);
        verify(gateway, times(1)).create(anyString(), eq(IncidentSeverity.HIGH));
        assertEquals("TEST-42", store(publications).find(event.id().value()).orElseThrow().externalReference());
    }

    @Test
    void storageFailureAfterCreateIsSanitizedAndReconcilesWithoutAnotherCreate() {
        var failingRepository = mock(TicketPublicationJpaRepository.class, delegatesTo(publications));
        doThrow(new DataAccessResourceFailureException("SECRET database detail"))
                .when(failingRepository).complete(anyString(), anyString(), any(), anyString(), anyString());
        when(gateway.create(anyString(), eq(IncidentSeverity.HIGH))).thenReturn("TEST-43");
        when(gateway.findByMarker(anyString())).thenReturn(Optional.of("TEST-43"));

        var exception = assertThrows(TicketPublicationUncertainException.class,
                () -> useCase(failingRepository).prepare(event, analysis));
        assertFalse(exception.toString().contains("SECRET"));
        assertNull(exception.getCause());
        assertStatus(TicketProposalStatus.PUBLICATION_UNCERTAIN);
        assertNull(store(publications).find(event.id().value()).orElseThrow().externalReference());
        assertEquals(TicketPreparationStatus.ALREADY_PUBLISHED,
                useCase(publications).prepare(event, analysis).status());
        assertStatus(TicketProposalStatus.PUBLISHED);
        verify(gateway, times(1)).create(anyString(), eq(IncidentSeverity.HIGH));
        assertEquals("TEST-43", store(publications).find(event.id().value()).orElseThrow().externalReference());
    }

    private PrepareIncidentTicketUseCase useCase(TicketPublicationJpaRepository repository) {
        return new PrepareIncidentTicketUseCase(
                new JiraCloudPublisher(JiraCloudPublisherTest.settings(), store(repository), gateway), proposalStore);
    }

    private JpaTicketPublicationStore store(TicketPublicationJpaRepository repository) {
        return new JpaTicketPublicationStore(repository, transactions, "jira", "synthetic.atlassian.net/TEST");
    }

    private void assertStatus(TicketProposalStatus status) {
        assertEquals(status, proposalStore.findByEventId(event.id()).orElseThrow().status());
    }
}
