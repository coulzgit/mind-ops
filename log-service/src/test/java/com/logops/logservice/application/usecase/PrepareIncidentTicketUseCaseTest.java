package com.logops.logservice.application.usecase;

import com.logops.logservice.application.port.in.PrepareIncidentTicketPort;
import com.logops.logservice.application.port.out.BacklogTicketPublisherPort;
import com.logops.logservice.application.port.out.IncidentTicketProposalRepositoryPort;
import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import com.logops.logservice.domain.enums.TicketPreparationStatus;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.LogAnalysis;
import com.logops.logservice.domain.model.LogEnvironment;
import com.logops.logservice.domain.model.LogEvent;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.domain.model.LogSource;
import com.logops.logservice.domain.model.TicketPublication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrepareIncidentTicketUseCaseTest {

    @Mock
    private BacklogTicketPublisherPort publisher;

    @Mock
    private IncidentTicketProposalRepositoryPort proposalRepository;

    @Test
    void rejectsLowAndMediumSeverity() {
        LogEvent event = event();
        LogAnalysis low = analysis(event, IncidentSeverity.LOW);

        PrepareIncidentTicketPort.TicketPreparationResult result =
                useCase().prepare(event, low);

        assertEquals(TicketPreparationStatus.REJECTED_LOW_SEVERITY, result.status());
        verify(publisher, never()).findPublished(event.id());
        verifyNoInteractions(proposalRepository);
    }

    @Test
    void publishesHighSeverityProposalOnce() {
        LogEvent event = event();
        LogAnalysis analysis = analysis(event, IncidentSeverity.HIGH);
        when(publisher.findPublished(event.id())).thenReturn(Optional.empty());
        when(publisher.publish(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new TicketPublication("TICKET-123"));
        when(proposalRepository.findByEventId(event.id())).thenReturn(Optional.empty());
        when(proposalRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PrepareIncidentTicketPort.TicketPreparationResult result =
                useCase().prepare(event, analysis);

        assertEquals(TicketPreparationStatus.PUBLISHED, result.status());
        assertNotNull(result.proposal());
        assertEquals(TicketProposalStatus.PUBLISHED, result.proposal().status());
        assertEquals("TICKET-123", result.publication().reference());
        assertProposalEvidence(result.proposal());
        ArgumentCaptor<IncidentTicketProposal> saved =
                ArgumentCaptor.forClass(IncidentTicketProposal.class);
        verify(proposalRepository, times(2)).save(saved.capture());
        assertEquals(TicketProposalStatus.PROPOSED, saved.getAllValues().getFirst().status());
        assertEquals(TicketProposalStatus.PUBLISHED, saved.getAllValues().getLast().status());
    }

    @Test
    void avoidsDuplicatePublicationForKnownEvent() {
        LogEvent event = event();
        LogAnalysis analysis = analysis(event, IncidentSeverity.CRITICAL);
        TicketPublication existing = new TicketPublication("TICKET-456");
        when(publisher.findPublished(event.id())).thenReturn(Optional.of(existing));

        PrepareIncidentTicketPort.TicketPreparationResult result =
                useCase().prepare(event, analysis);

        assertEquals(TicketPreparationStatus.ALREADY_PUBLISHED, result.status());
        assertEquals(existing, result.publication());
        verify(publisher, never()).publish(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(proposalRepository);
    }

    @Test
    void propagatesPublicationFailure() {
        LogEvent event = event();
        LogAnalysis analysis = analysis(event, IncidentSeverity.HIGH);
        when(publisher.findPublished(event.id())).thenReturn(Optional.empty());
        when(publisher.publish(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new TicketPublicationException("backlog unavailable"));
        when(proposalRepository.findByEventId(event.id())).thenReturn(Optional.empty());
        when(proposalRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(TicketPublicationException.class,
                () -> useCase().prepare(event, analysis));
        ArgumentCaptor<IncidentTicketProposal> saved =
                ArgumentCaptor.forClass(IncidentTicketProposal.class);
        verify(proposalRepository, times(2)).save(saved.capture());
        assertEquals(TicketProposalStatus.PUBLICATION_FAILED,
                saved.getAllValues().getLast().status());
    }

    @Test
    void rejectsEventAndAnalysisWithDifferentIdentifiers() {
        LogEvent event = event();
        LogAnalysis analysis = new LogAnalysis(
                LogEventId.newId(), LogLevel.ERROR,
                IncidentFamily.APPLICATION, IncidentSeverity.HIGH);

        assertThrows(IllegalArgumentException.class,
                () -> useCase().prepare(event, analysis));
    }

    private PrepareIncidentTicketPort useCase() {
        return new PrepareIncidentTicketUseCase(publisher, proposalRepository);
    }

    private void assertProposalEvidence(IncidentTicketProposal proposal) {
        verify(publisher).publish(org.mockito.ArgumentMatchers.argThat(published ->
                published.status().name().equals("PROPOSED")
                        && published.eventId().equals(proposal.eventId())));
        assertNotNull(proposal.evidence());
    }

    private LogEvent event() {
        return new LogEvent(
                LogEventId.newId(),
                new LogSource("server"),
                new LogEnvironment("test"),
                Instant.parse("2026-12-04T12:00:00Z"),
                LogLevel.ERROR,
                "api",
                Optional.of("trace-123"),
                "Payment failed",
                Optional.of("IllegalStateException"),
                Map.of());
    }

    private LogAnalysis analysis(LogEvent event, IncidentSeverity severity) {
        return new LogAnalysis(
                event.id(),
                LogLevel.ERROR,
                IncidentFamily.APPLICATION,
                severity);
    }
}
