package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.TicketProposalStatus;
import com.logops.logservice.domain.model.IncidentTicketProposal;
import com.logops.logservice.domain.model.IncidentTicketProposalId;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.infrastructure.ticketpublication.TicketPublicationStore;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class JiraCloudPublisherTest {
    private final JiraCloudSettings settings = settings();
    private final TicketPublicationStore store = mock(TicketPublicationStore.class);
    private final JiraGateway gateway = mock(JiraGateway.class);
    private final JiraCloudPublisher publisher = new JiraCloudPublisher(settings, store, gateway);
    private final LogEventId event = LogEventId.newId();

    static JiraCloudSettings settings() {
        return new JiraCloudSettings(URI.create("https://synthetic.atlassian.net"),
                "TEST", "10000", "10001", "10002", Duration.ofSeconds(2), true, true, true);
    }

    static IncidentTicketProposal proposal(LogEventId event, IncidentSeverity severity) {
        return new IncidentTicketProposal(IncidentTicketProposalId.newId(), event,
                "SECRET summary", List.of("SECRET evidence"), severity, "SECRET recommendation",
                IncidentFamily.SECURITY, TicketProposalStatus.PROPOSED, Instant.now());
    }

    @Test
    void createsAndPersistsOnlyAfterReservation() {
        when(store.reserve(any(), any())).thenReturn(true);
        when(gateway.create(any(), any())).thenReturn("TEST-12");
        assertEquals("TEST-12", publisher.publish(proposal(event, IncidentSeverity.HIGH)).reference());
        var order = inOrder(store, gateway);
        order.verify(store).reserve(org.mockito.ArgumentMatchers.eq(event.value()), any());
        order.verify(gateway).create(any(), org.mockito.ArgumentMatchers.eq(IncidentSeverity.HIGH));
        order.verify(store).complete(org.mockito.ArgumentMatchers.eq(event.value()), any(),
                org.mockito.ArgumentMatchers.eq("TEST-12"));
    }

    @Test
    void ineligibleSeverityFailsWithoutReservation() {
        for (var severity : IncidentSeverity.values()) {
            if (severity != IncidentSeverity.HIGH && severity != IncidentSeverity.CRITICAL) {
                assertThrows(IllegalArgumentException.class,
                        () -> publisher.publish(proposal(event, severity)));
            }
        }
        verifyNoInteractions(store, gateway);
    }

    @Test
    void returnsExistingReferenceWithoutCallingJira() {
        when(store.reserve(any(), any())).thenReturn(false);
        when(store.find(event.value()))
                .thenReturn(Optional.of(new TicketPublicationStore.Reservation("marker", "TEST-12")));
        assertEquals("TEST-12", publisher.publish(proposal(event, IncidentSeverity.CRITICAL)).reference());
        verifyNoInteractions(gateway);
        verify(store, never()).complete(any(), any(), any());
    }

    @Test
    void missingReservationAfterConflictFailsWithoutCallingJira() {
        when(store.reserve(any(), any())).thenReturn(false);
        when(store.find(event.value())).thenReturn(Optional.empty());
        assertThrows(TicketPublicationException.class,
                () -> publisher.publish(proposal(event, IncidentSeverity.HIGH)));
        verifyNoInteractions(gateway);
    }

    @Test
    void uncertainOutcomeDoesNotCreateAgainUntilFound() {
        when(store.reserve(any(), any())).thenReturn(false);
        when(store.find(event.value())).thenReturn(Optional.of(new TicketPublicationStore.Reservation("marker", null)));
        when(gateway.findByMarker("marker")).thenReturn(Optional.empty(), Optional.of("TEST-12"));
        assertThrows(TicketPublicationException.class, () -> publisher.publish(proposal(event, IncidentSeverity.HIGH)));
        assertEquals("TEST-12", publisher.publish(proposal(event, IncidentSeverity.HIGH)).reference());
        verify(gateway, never()).create(any(), any());
        verify(store).complete(event.value(), "marker", "TEST-12");
    }

    @Test
    void publicationErrorsNeverClaimSuccess() {
        when(store.reserve(any(), any())).thenReturn(true);
        when(gateway.create(any(), any())).thenThrow(new TicketPublicationException("uncertain"));
        assertThrows(TicketPublicationException.class, () -> publisher.publish(proposal(event, IncidentSeverity.HIGH)));
        verify(store, never()).complete(any(UUID.class), any(), any());
    }

    @Test
    void requiresPublisherDependencies() {
        assertThrows(NullPointerException.class, () -> new JiraCloudPublisher(null, store, gateway));
        assertThrows(NullPointerException.class, () -> new JiraCloudPublisher(settings, null, gateway));
        assertThrows(NullPointerException.class, () -> new JiraCloudPublisher(settings, store, null));
    }

    @Test
    void refusesUnapprovedPolicyMappingAndRedaction() {
        for (boolean[] flags : List.of(new boolean[] {false, true, true}, new boolean[] {true, false, true},
                new boolean[] {true, true, false})) {
            assertThrows(IllegalArgumentException.class, () -> new JiraCloudSettings(
                    URI.create("https://synthetic.atlassian.net"), "TEST", "1", "2", "3",
                    Duration.ofSeconds(1), flags[0], flags[1], flags[2]));
        }
        assertThrows(IllegalArgumentException.class, () -> new JiraCloudSettings(
                URI.create("https://attacker.example"), "TEST", "1", "2", "3",
                Duration.ofSeconds(1), true, true, true));
        assertThrows(IllegalArgumentException.class, () -> new JiraCloudSettings(
                URI.create("https://synthetic.atlassian.net"), "TEST", "1", "2", "3",
                Duration.ofSeconds(1), true, true, true, Map.of("summary", "unapproved")));
        assertThrows(IllegalArgumentException.class, () -> new JiraCredentials("", "token"));
    }
}
