package com.logops.logservice.infrastructure.persistence.repository;

import com.logops.logservice.infrastructure.persistence.entity.LogAnalysisEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataLogAnalysisRepository
        extends JpaRepository<LogAnalysisEntity, UUID> {
}
