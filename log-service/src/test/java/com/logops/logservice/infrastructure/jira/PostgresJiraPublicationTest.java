package com.logops.logservice.infrastructure.jira;

import com.logops.logservice.application.port.out.TicketPublicationException;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.model.LogEventId;
import com.logops.logservice.infrastructure.ticketpublication.PostgresTicketPublicationStore;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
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
class PostgresJiraPublicationTest {
    private JdbcTemplate jdbc;
    private DataSourceTransactionManager transactions;
    private PostgresTicketPublicationStore store;
    private final LogEventId event = LogEventId.newId();
    private final JiraCloudSettings settings = JiraCloudPublisherTest.settings();

    @BeforeEach
    void setup() throws Exception {
        var source = new DriverManagerDataSource(System.getenv("MINDOPS_JIRA_TEST_POSTGRES_URL"),
                System.getenv("MINDOPS_JIRA_TEST_POSTGRES_USERNAME"),
                System.getenv("MINDOPS_JIRA_TEST_POSTGRES_PASSWORD"));
        jdbc = new JdbcTemplate(source);
        transactions = new DataSourceTransactionManager(source);
        if (Boolean.FALSE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = current_schema() AND table_name = 'ticket_publications')",
                Boolean.class))) {
            try (var connection = source.getConnection()) {
                ScriptUtils.executeSqlScript(connection,
                        new ClassPathResource("db/migration/V3__ticket_publications.sql"));
            }
        }
        store = jiraStore();
    }

    @AfterEach
    void cleanEvent() {
        if (jdbc != null) {
            jdbc.update("DELETE FROM ticket_publications WHERE event_id = ?", event.value());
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
        var github = new PostgresTicketPublicationStore(jdbc, transactions, "github",
                "synthetic.atlassian.net/TEST");
        var anotherProject = new PostgresTicketPublicationStore(jdbc, transactions, "jira",
                "synthetic.atlassian.net/OTHER");
        var trello = new PostgresTicketPublicationStore(jdbc, transactions, "trello", "board-1");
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
        var publisher = new JiraCloudPublisher(settings,
                new JiraCredentials("test@example.invalid", "synthetic"), jdbc, transactions);
        assertEquals("TEST-99", publisher.findPublished(event).orElseThrow().reference());
    }

    @Test
    void rejectsInvalidScopes() {
        assertThrows(IllegalArgumentException.class,
                () -> new PostgresTicketPublicationStore(jdbc, transactions, "", "destination"));
        assertThrows(IllegalArgumentException.class,
                () -> new PostgresTicketPublicationStore(jdbc, transactions, "jira", " "));
    }

    private PostgresTicketPublicationStore jiraStore() {
        return new PostgresTicketPublicationStore(jdbc, transactions, "jira",
                settings.instance().getHost() + "/" + settings.project());
    }

    private static String marker() {
        return "mindops-" + java.util.UUID.randomUUID().toString().replace("-", "");
    }
}
