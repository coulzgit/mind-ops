package com.logops.logservice.infrastructure.persistence.repository;

import com.logops.logservice.infrastructure.persistence.entity.TicketPublicationEntity;
import com.logops.logservice.infrastructure.persistence.entity.TicketPublicationId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface TicketPublicationJpaRepository extends JpaRepository<TicketPublicationEntity, TicketPublicationId> {
    @Modifying
    @Query(value = """
            INSERT INTO log_ticket_publications (provider, destination, event_id, marker)
            VALUES (:provider, :destination, :eventId, :marker)
            ON CONFLICT (provider, destination, event_id) DO NOTHING
            """, nativeQuery = true)
    int reserve(@Param("provider") String provider, @Param("destination") String destination,
            @Param("eventId") UUID eventId, @Param("marker") String marker);

    @Modifying
    @Query(value = """
            UPDATE log_ticket_publications SET external_reference = :reference
            WHERE provider = :provider AND destination = :destination AND event_id = :eventId
            AND marker = :marker AND (external_reference IS NULL OR external_reference = :reference)
            """, nativeQuery = true)
    int complete(@Param("provider") String provider, @Param("destination") String destination,
            @Param("eventId") UUID eventId, @Param("marker") String marker,
            @Param("reference") String reference);
}
