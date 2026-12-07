package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.infrastructure.persistence.repository.TicketPublicationJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.PlatformTransactionManager;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class JiraCloudFactoryTest {
    private final TicketPublicationJpaRepository repository = mock(TicketPublicationJpaRepository.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);

    @Test
    void requiresExplicitApprovalsAndReadsExternalConfiguration() {
        var env = new MockEnvironment()
                .withProperty("mindops.jira.instance", "https://synthetic.atlassian.net")
                .withProperty("mindops.jira.project", "TEST")
                .withProperty("mindops.jira.issue-type-id", "10000")
                .withProperty("mindops.jira.high-priority-id", "10001")
                .withProperty("mindops.jira.critical-priority-id", "10002")
                .withProperty("mindops.jira.timeout", "PT2S")
                .withProperty("mindops.jira.email", "synthetic@example.invalid")
                .withProperty("mindops.jira.api-token", "synthetic-token")
                .withProperty("mindops.jira.custom-fields[customfield_123]", "approved-static-value");
        assertThrows(IllegalArgumentException.class, () -> JiraCloudFactory.create(env, repository, transactions));
        env.setProperty("mindops.jira.policy-approved", "true");
        env.setProperty("mindops.jira.mapping-approved", "true");
        env.setProperty("mindops.jira.redaction-approved", "true");
        assertNotNull(JiraCloudFactory.create(env, repository, transactions));
        env.setProperty("mindops.jira.instance", "https://secret-token@[invalid");
        var error = assertThrows(IllegalArgumentException.class, () -> JiraCloudFactory.create(env, repository, transactions));
        org.junit.jupiter.api.Assertions.assertFalse(error.toString().contains("secret-token"));
    }
}
