package com.logops.logservice.infrastructure.persistence.adapter;

import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.infrastructure.persistence.repository.TicketPublicationJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class JpaTicketPublicationStoreTest {
    private final TicketPublicationJpaRepository repository = mock(TicketPublicationJpaRepository.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final JpaTicketPublicationStore store =
            new JpaTicketPublicationStore(repository, transactions, "jira", "test");
    private final UUID event = UUID.randomUUID();

    @Test
    void translatesRepositoryFailuresWithoutExposingDetails() {
        when(transactions.getTransaction(any())).thenAnswer(invocation -> new SimpleTransactionStatus());
        when(repository.reserve(anyString(), anyString(), any(), anyString()))
                .thenThrow(new DataAccessResourceFailureException("SECRET reserve"));
        when(repository.findById(any())).thenThrow(new DataAccessResourceFailureException("SECRET find"));
        when(repository.complete(anyString(), anyString(), any(), anyString(), anyString()))
                .thenThrow(new DataAccessResourceFailureException("SECRET complete"));

        assertSanitized(assertThrows(TicketPublicationException.class, () -> store.reserve(event, "marker")));
        assertSanitized(assertThrows(TicketPublicationException.class, () -> store.find(event)));
        assertSanitized(assertThrows(TicketPublicationException.class, () -> store.complete(event, "marker", "TEST-1")));
    }

    @Test
    void translatesCommitFailureWithoutExposingDetails() {
        when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(repository.complete(anyString(), anyString(), any(), anyString(), anyString())).thenReturn(1);
        doThrow(new TransactionSystemException("SECRET commit")).when(transactions).commit(any());

        assertSanitized(assertThrows(TicketPublicationException.class,
                () -> store.complete(event, "marker", "TEST-1")));
    }

    private void assertSanitized(TicketPublicationException exception) {
        assertEquals("Ticket publication storage failed", exception.getMessage());
        assertNull(exception.getCause());
    }
}
