package com.logops.logservice.infrastructure.ticketpublication;

import com.logops.logservice.application.port.out.TicketPublicationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.UUID;

public final class PostgresTicketPublicationStore implements TicketPublicationStore {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final String provider;
    private final String destination;

    public PostgresTicketPublicationStore(JdbcTemplate jdbc, PlatformTransactionManager manager,
            String provider, String destination) {
        if (provider == null || provider.isBlank() || provider.length() > 64
                || destination == null || destination.isBlank() || destination.length() > 320) {
            throw new IllegalArgumentException("Invalid ticket publication scope");
        }
        this.jdbc = jdbc;
        this.transactions = new TransactionTemplate(manager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.provider = provider;
        this.destination = destination;
    }

    @Override
    public boolean reserve(UUID eventId, String marker) {
        return Boolean.TRUE.equals(transactions.execute(status -> jdbc.update("""
                INSERT INTO ticket_publications (provider, destination, event_id, marker)
                VALUES (?, ?, ?, ?) ON CONFLICT (provider, destination, event_id) DO NOTHING
                """, provider, destination, eventId, marker) == 1));
    }

    @Override
    public Optional<Reservation> find(UUID eventId) {
        return transactions.execute(status -> jdbc.query("""
                SELECT marker, external_reference FROM ticket_publications
                WHERE provider = ? AND destination = ? AND event_id = ?
                """, (rs, row) -> new Reservation(rs.getString(1), rs.getString(2)),
                provider, destination, eventId).stream().findFirst());
    }

    @Override
    public void complete(UUID eventId, String marker, String externalReference) {
        transactions.executeWithoutResult(status -> {
            int count = jdbc.update("""
                    UPDATE ticket_publications SET external_reference = ?
                    WHERE provider = ? AND destination = ? AND event_id = ? AND marker = ?
                    AND (external_reference IS NULL OR external_reference = ?)
                    """, externalReference, provider, destination, eventId, marker, externalReference);
            if (count != 1) {
                throw new TicketPublicationException("Ticket publication state conflict");
            }
        });
    }
}
