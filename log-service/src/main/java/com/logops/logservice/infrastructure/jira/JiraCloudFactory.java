package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.infrastructure.persistence.adapter.JpaTicketPublicationStore;
import com.logops.logservice.infrastructure.persistence.repository.TicketPublicationJpaRepository;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.transaction.PlatformTransactionManager;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

public final class JiraCloudFactory {
    private JiraCloudFactory() { }

    public static JiraCloudPublisher create(Environment environment, TicketPublicationJpaRepository repository,
            PlatformTransactionManager transactions) {
        var fields = Binder.get(environment).bind("mindops.jira.custom-fields",
                Bindable.mapOf(String.class, String.class)).orElse(Map.of());
        var settings = new JiraCloudSettings(
                instance(environment),
                environment.getRequiredProperty("mindops.jira.project"),
                environment.getRequiredProperty("mindops.jira.issue-type-id"),
                environment.getRequiredProperty("mindops.jira.high-priority-id"),
                environment.getRequiredProperty("mindops.jira.critical-priority-id"),
                Duration.parse(environment.getRequiredProperty("mindops.jira.timeout")),
                approved(environment, "policy"), approved(environment, "mapping"),
                approved(environment, "redaction"), fields);
        var credentials = new JiraCredentials(environment.getRequiredProperty("mindops.jira.email"),
                environment.getRequiredProperty("mindops.jira.api-token"));
        var store = new JpaTicketPublicationStore(repository, transactions, "jira",
                settings.instance().getHost() + "/" + settings.project());
        return new JiraCloudPublisher(settings, store, new JiraCloudHttpGateway(settings, credentials));
    }

    private static boolean approved(Environment environment, String name) {
        return "true".equals(environment.getProperty("mindops.jira." + name + "-approved"));
    }

    private static URI instance(Environment environment) {
        try {
            return URI.create(environment.getRequiredProperty("mindops.jira.instance"));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid Jira instance URI");
        }
    }
}
