package com.mindops.ragservice.infrastructure.persistence;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RagDatabaseResourcesTest {
    @Test
    void rejectsThePrimaryLogDatabaseUrl() {
        String url = "jdbc:postgresql://localhost:5434/logops";

        assertThatThrownBy(() -> new RagDatabaseResources(url, url,
                "rag_app", "synthetic-password", "rag_migrator", "synthetic-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("RAG database must be separate from the primary database");
    }

    @Test
    void requiresThePrimaryDatabaseUrlForSeparationChecks() {
        assertThatThrownBy(() -> new RagDatabaseResources("jdbc:postgresql://localhost:55435/rag", "",
                "rag_app", "synthetic-password", "rag_migrator", "synthetic-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Primary database URL must be configured");
    }

    @Test
    void requiresPostgreSqlForTheRagDatabase() {
        assertThatThrownBy(() -> new RagDatabaseResources("jdbc:h2:mem:rag",
                "jdbc:postgresql://localhost:5434/logops",
                "rag_app", "synthetic-password", "rag_migrator", "synthetic-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("RAG database URL must target PostgreSQL");
    }

    @Test
    void requiresApplicationDatabaseCredentials() {
        assertThatThrownBy(() -> new RagDatabaseResources("jdbc:postgresql://localhost:55435/rag",
                "jdbc:postgresql://localhost:5434/logops", "", "",
                "rag_migrator", "synthetic-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("RAG database credentials must be configured");
    }

    @Test
    void requiresDistinctApplicationAndMigrationRoles() {
        assertThatThrownBy(() -> new RagDatabaseResources("jdbc:postgresql://localhost:55435/rag",
                "jdbc:postgresql://localhost:5434/logops", "rag", "synthetic-password",
                "rag", "synthetic-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("RAG application and migration roles must be distinct");
    }
}
