package com.logops.logservice.infrastructure.persistence.adapter;

import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.infrastructure.persistence.entity.TicketPublicationId;
import com.logops.logservice.infrastructure.persistence.repository.TicketPublicationJpaRepository;
import com.logops.logservice.infrastructure.ticketpublication.TicketPublicationStore;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.UUID;

public final class JpaTicketPublicationStore implements TicketPublicationStore {
    private final TicketPublicationJpaRepository repository;
    private final TransactionTemplate transactions;
    private final String provider;
    private final String destination;

    public JpaTicketPublicationStore(TicketPublicationJpaRepository repository, PlatformTransactionManager manager,
            String provider, String destination) {
        if (provider == null || provider.isBlank() || provider.length() > 64
                || destination == null || destination.isBlank() || destination.length() > 320) {
            throw new IllegalArgumentException("Invalid ticket publication scope");
        }
        this.repository = repository;
        this.transactions = new TransactionTemplate(manager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.provider = provider;
        this.destination = destination;
    }

    @Override
    public boolean reserve(UUID eventId, String marker) {
        return Boolean.TRUE.equals(transactions.execute(status ->
                repository.reserve(provider, destination, eventId, marker) == 1));
    }

    @Override
    public Optional<Reservation> find(UUID eventId) {
        return transactions.execute(status -> repository.findById(new TicketPublicationId(provider, destination, eventId))
                .map(entity -> new Reservation(entity.getMarker(), entity.getExternalReference())));
    }

    @Override
    public void complete(UUID eventId, String marker, String externalReference) {
        transactions.executeWithoutResult(status -> {
            int count = repository.complete(provider, destination, eventId, marker, externalReference);
            if (count != 1) {
                throw new TicketPublicationException("Ticket publication state conflict");
            }
        });
    }
}
