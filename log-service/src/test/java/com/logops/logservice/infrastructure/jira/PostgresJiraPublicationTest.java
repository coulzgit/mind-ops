package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.infrastructure.persistence.adapter.JpaTicketPublicationStore;
import com.logops.logservice.infrastructure.persistence.repository.TicketPublicationJpaRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "MINDOPS_JIRA_TEST_POSTGRES_URL", matches = ".+")
@SpringBootTest(classes = PostgresJiraPublicationTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class PostgresJiraPublicationTest {
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PlatformTransactionManager transactions;
    @Autowired
    private TicketPublicationJpaRepository repository;
    private JpaTicketPublicationStore store;
    private final LogEventId event = LogEventId.newId();
    private final JiraCloudSettings settings = JiraCloudPublisherTest.settings();

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("MINDOPS_JIRA_TEST_POSTGRES_URL"));
        registry.add("spring.datasource.username", () -> System.getenv("MINDOPS_JIRA_TEST_POSTGRES_USERNAME"));
        registry.add("spring.datasource.password", () -> System.getenv("MINDOPS_JIRA_TEST_POSTGRES_PASSWORD"));
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @BeforeEach
    void setup() {
        store = jiraStore();
    }

    @AfterEach
    void cleanEvent() {
        if (jdbc != null) {
            jdbc.update("DELETE FROM log_ticket_publications WHERE event_id = ?", event.value());
        }
    }

    @Test
    void concurrentCallsReserveOnceAndSurviveRestart() throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var creates = new AtomicInteger();
        JiraGateway gateway = new JiraGateway() {
            public String create(String marker, IncidentSeverity severity) {
                creates.incrementAndGet();
                entered.countDown();
                try {
                    if (!release.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("timeout");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(exception);
                }
                return "TEST-99";
            }
            public Optional<String> findByMarker(String marker) { return Optional.empty(); }
        };
        var first = new JiraCloudPublisher(settings, store, gateway);
        var restarted = new JiraCloudPublisher(settings, jiraStore(),
                gateway);
        try (var pool = Executors.newSingleThreadExecutor()) {
            var pending = pool.submit(() -> first.publish(JiraCloudPublisherTest.proposal(event, IncidentSeverity.HIGH)));
            try {
                assertTrue(entered.await(10, TimeUnit.SECONDS));
                assertThrows(TicketPublicationException.class,
                        () -> restarted.publish(JiraCloudPublisherTest.proposal(event, IncidentSeverity.HIGH)));
            } finally {
                release.countDown();
            }
            assertEquals("TEST-99", pending.get(10, TimeUnit.SECONDS).reference());
        }
        assertEquals(1, creates.get());
        assertEquals("TEST-99", restarted.findPublished(event).orElseThrow().reference());
    }

    @Test
    void uncertainReservationSurvivesRollbackAndReconcilesAfterRestart() {
        var marker = "mindops-" + java.util.UUID.randomUUID().toString().replace("-", "");
        assertThrows(IllegalStateException.class, () -> new TransactionTemplate(transactions).execute(status -> {
            assertTrue(store.reserve(event.value(), marker));
            throw new IllegalStateException("outer rollback");
        }));
        var restarted = jiraStore();
        assertEquals(marker, restarted.find(event.value()).orElseThrow().marker());
        JiraGateway gateway = new JiraGateway() {
            public String create(String value, IncidentSeverity severity) { fail("must not recreate"); return null; }
            public Optional<String> findByMarker(String value) { return Optional.of("TEST-77"); }
        };
        assertEquals("TEST-77", new JiraCloudPublisher(settings, restarted, gateway)
                .findPublished(event).orElseThrow().reference());
        assertEquals("TEST-77", store.find(event.value()).orElseThrow().externalReference());
    }

    @Test
    void simulatedJiraReceiptAndReferenceSurviveNewPublisherInstance() throws Exception {
        var requests = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/rest/api/3/issue", exchange -> {
            requests.incrementAndGet();
            var body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            assertFalse(body.contains("SECRET"));
            byte[] response = "{\"key\":\"TEST-88\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            var endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            var gateway = new JiraCloudHttpGateway(settings, new JiraCredentials("test@example.invalid", "synthetic"),
                    endpoint, HttpClient.newHttpClient());
            var first = new JiraCloudPublisher(settings, store, gateway);
            assertEquals("TEST-88", first.publish(JiraCloudPublisherTest.proposal(event, IncidentSeverity.HIGH))
                    .reference());
            var restarted = new JiraCloudPublisher(settings,
                    jiraStore(), gateway);
            assertEquals("TEST-88", restarted.publish(JiraCloudPublisherTest.proposal(event, IncidentSeverity.HIGH))
                    .reference());
            assertEquals(1, requests.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void simulatedTimeoutReconcilesWithoutAnotherCreate() throws Exception {
        var creates = new AtomicInteger();
        var release = new CountDownLatch(1);
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try (var workers = Executors.newCachedThreadPool()) {
            server.setExecutor(workers);
            server.createContext("/rest/api/3/issue", exchange -> {
                creates.incrementAndGet();
                try {
                    if (!release.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("test timeout");
                    byte[] response = "{\"key\":\"TEST-66\"}".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(201, response.length);
                    exchange.getResponseBody().write(response);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } finally {
                    exchange.close();
                }
            });
            server.createContext("/rest/api/3/search/jql", exchange -> {
                byte[] response = "{\"isLast\":true,\"issues\":[{\"key\":\"TEST-66\"}]}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
                exchange.close();
            });
            server.start();
            try {
                var shortSettings = new JiraCloudSettings(URI.create("https://synthetic.atlassian.net"),
                        "TEST", "10000", "10001", "10002", Duration.ofMillis(500), true, true, true);
                var gateway = new JiraCloudHttpGateway(shortSettings, new JiraCredentials("test@example.invalid", "synthetic"),
                        URI.create("http://127.0.0.1:" + server.getAddress().getPort()), HttpClient.newHttpClient());
                var first = new JiraCloudPublisher(shortSettings, store, gateway);
                assertThrows(TicketPublicationException.class,
                        () -> first.publish(JiraCloudPublisherTest.proposal(event, IncidentSeverity.HIGH)));
                var restarted = new JiraCloudPublisher(shortSettings,
                        jiraStore(), gateway);
                assertEquals("TEST-66", restarted.publish(JiraCloudPublisherTest.proposal(event, IncidentSeverity.HIGH))
                        .reference());
                assertEquals(1, creates.get());
            } finally {
                release.countDown();
                server.stop(0);
            }
        }
    }

    @Test
    void isolatesReservationsByProviderAndDestination() {
        var github = new JpaTicketPublicationStore(repository, transactions, "github",
                "synthetic.atlassian.net/TEST");
        var anotherProject = new JpaTicketPublicationStore(repository, transactions, "jira",
                "synthetic.atlassian.net/OTHER");
        var trello = new JpaTicketPublicationStore(repository, transactions, "trello", "board-1");
        assertTrue(store.reserve(event.value(), marker()));
        assertFalse(store.reserve(event.value(), marker()));
        assertTrue(github.reserve(event.value(), marker()));
        assertTrue(anotherProject.reserve(event.value(), marker()));
        assertTrue(trello.reserve(event.value(), marker()));
        var original = store.find(event.value()).orElseThrow();
        store.complete(event.value(), original.marker(), "TEST-99");
        assertEquals("TEST-99", jiraStore().find(event.value()).orElseThrow().externalReference());
        assertNull(github.find(event.value()).orElseThrow().externalReference());
        assertNull(anotherProject.find(event.value()).orElseThrow().externalReference());
        assertNull(trello.find(event.value()).orElseThrow().externalReference());
        assertThrows(TicketPublicationException.class,
                () -> store.complete(event.value(), original.marker(), "TEST-100"));
        var env = new MockEnvironment()
                .withProperty("mindops.jira.instance", "https://synthetic.atlassian.net")
                .withProperty("mindops.jira.project", "TEST")
                .withProperty("mindops.jira.issue-type-id", "10000")
                .withProperty("mindops.jira.high-priority-id", "10001")
                .withProperty("mindops.jira.critical-priority-id", "10002")
                .withProperty("mindops.jira.timeout", "PT2S")
                .withProperty("mindops.jira.email", "test@example.invalid")
                .withProperty("mindops.jira.api-token", "synthetic")
                .withProperty("mindops.jira.policy-approved", "true")
                .withProperty("mindops.jira.mapping-approved", "true")
                .withProperty("mindops.jira.redaction-approved", "true");
        var publisher = JiraCloudFactory.create(env, repository, transactions);
        assertEquals("TEST-99", publisher.findPublished(event).orElseThrow().reference());
    }

    @Test
    void rejectsInvalidScopes() {
        assertThrows(IllegalArgumentException.class,
                () -> new JpaTicketPublicationStore(repository, transactions, "", "destination"));
        assertThrows(IllegalArgumentException.class,
                () -> new JpaTicketPublicationStore(repository, transactions, "jira", " "));
    }

    @Test
    void simultaneousReservationsHaveOneWinner() throws Exception {
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Boolean> reserve = () -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("test timeout");
                return jiraStore().reserve(event.value(), marker());
            };
            var first = pool.submit(reserve);
            var second = pool.submit(reserve);
            try {
                assertTrue(ready.await(10, TimeUnit.SECONDS));
            } finally {
                start.countDown();
            }
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertTrue(store.find(event.value()).isPresent());
        }
    }

    private JpaTicketPublicationStore jiraStore() {
        return new JpaTicketPublicationStore(repository, transactions, "jira",
                settings.instance().getHost() + "/" + settings.project());
    }

    private static String marker() {
        return "mindops-" + java.util.UUID.randomUUID().toString().replace("-", "");
    }

    @SpringBootApplication
    @EntityScan(basePackages = "com.logops.logservice.infrastructure.persistence.entity")
    @EnableJpaRepositories(basePackages = "com.logops.logservice.infrastructure.persistence.repository")
    static class TestApplication { }
}
