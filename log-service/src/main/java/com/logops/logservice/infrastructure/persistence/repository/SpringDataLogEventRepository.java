package com.logops.logservice.infrastructure.persistence.repository;

import com.logops.logservice.infrastructure.persistence.entity.LogEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataLogEventRepository
        extends JpaRepository<LogEventEntity, UUID> {
}
