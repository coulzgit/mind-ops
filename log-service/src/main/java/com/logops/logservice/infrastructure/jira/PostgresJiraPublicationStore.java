package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.TicketPublicationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.UUID;

public final class PostgresJiraPublicationStore implements JiraPublicationStore {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final String host;
    private final String project;

    public PostgresJiraPublicationStore(JdbcTemplate jdbc, PlatformTransactionManager manager,
            JiraCloudSettings settings) {
        this.jdbc = jdbc;
        this.transactions = new TransactionTemplate(manager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.host = settings.instance().getHost();
        this.project = settings.project();
    }

    @Override
    public boolean reserve(UUID eventId, String marker) {
        return Boolean.TRUE.equals(transactions.execute(status -> jdbc.update("""
                INSERT INTO jira_publications (instance_host, project_key, event_id, marker)
                VALUES (?, ?, ?, ?) ON CONFLICT (instance_host, project_key, event_id) DO NOTHING
                """, host, project, eventId, marker) == 1));
    }

    @Override
    public Optional<Reservation> find(UUID eventId) {
        return transactions.execute(status -> jdbc.query("""
                SELECT marker, issue_key FROM jira_publications
                WHERE instance_host = ? AND project_key = ? AND event_id = ?
                """, (rs, row) -> new Reservation(rs.getString(1), rs.getString(2)),
                host, project, eventId).stream().findFirst());
    }

    @Override
    public void complete(UUID eventId, String marker, String issueKey) {
        transactions.executeWithoutResult(status -> {
            int count = jdbc.update("""
                    UPDATE jira_publications SET issue_key = ?
                    WHERE instance_host = ? AND project_key = ? AND event_id = ? AND marker = ?
                    AND (issue_key IS NULL OR issue_key = ?)
                    """, issueKey, host, project, eventId, marker, issueKey);
            if (count != 1) {
                throw new TicketPublicationException("Jira publication state conflict");
            }
        });
    }
}
