package com.logops.logservice.infrastructure.persistence;

import com.logops.logservice.application.model.LogReadModels.Scope;
import com.logops.logservice.application.port.in.ReadLogsPort;
import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.infrastructure.persistence.adapter.JpaLogReadRepository;
import com.logops.logservice.infrastructure.persistence.repository.LogReadJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "MINDOPS_TEST_POSTGRES_URL", matches = ".+")
@SpringBootTest(classes = PostgresPersistenceIntegrationTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class PostgresLogReadConcurrencyTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TransactionTemplate transactions;
    @Autowired private ReadLogsPort reads;
    @Autowired private LogReadJpaRepository events;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        PostgresPersistenceIntegrationTest.databaseProperties(registry);
    }

    @Test
    void detailUsesOneAuthorizedSnapshotDuringConcurrentScopeChange() throws Exception {
        UUID id = UUID.randomUUID();
        UUID proposal = UUID.randomUUID();
        jdbc.update("insert into log_events (id,source,environment,occurred_at,level,service,message) "
                + "values (?, 'test', 'dev', current_timestamp, 'ERROR', 'api', 'test')", id);
        jdbc.update("insert into log_analyses (event_id,level,family,severity) "
                + "values (?, 'ERROR', 'SECURITY', 'HIGH')", id);
        jdbc.update("insert into log_ticket_proposals "
                + "(id,event_id,summary,severity,recommendation,family,status,created_at) "
                + "values (?, ?, 'test', 'HIGH', 'test', 'SECURITY', 'PROPOSED', current_timestamp)", proposal, id);
        var checked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var executor = Executors.newSingleThreadExecutor();
        try {
            var intercepted = (LogReadJpaRepository) Proxy.newProxyInstance(
                    LogReadJpaRepository.class.getClassLoader(), new Class<?>[] {LogReadJpaRepository.class},
                    (proxy, method, args) -> {
                        Object result;
                        try {
                            result = method.invoke(events, args);
                        } catch (InvocationTargetException exception) {
                            throw exception.getCause();
                        }
                        if (method.getName().equals("findAllowed")) {
                            checked.countDown();
                            if (!release.await(10, TimeUnit.SECONDS)) {
                                throw new IllegalStateException("Timed out waiting for writer");
                            }
                        }
                        return result;
                    });
            var scope = new Scope(Set.of("dev"), Set.of("api"));
            var adapter = new JpaLogReadRepository(intercepted);
            var reader = executor.submit(() -> transactions.execute(status -> adapter.detail(scope, id)));
            if (!checked.await(10, TimeUnit.SECONDS)) {
                reader.get(1, TimeUnit.SECONDS);
                throw new IllegalStateException("Reader did not reach authorization query");
            }
            transactions.executeWithoutResult(status -> {
                jdbc.update("update log_events set environment = 'prod' where id = ?", id);
                jdbc.update("update log_analyses set family = 'DATABASE' where event_id = ?", id);
                jdbc.update("update log_ticket_proposals set family = 'DATABASE' where event_id = ?", id);
            });
            release.countDown();
            var detail = reader.get(10, TimeUnit.SECONDS).orElseThrow();
            assertEquals(IncidentFamily.SECURITY, detail.analysis().family());
            assertEquals(IncidentFamily.SECURITY, detail.proposal().family());
            assertTrue(reads.detail(scope, id).isEmpty());
        } finally {
            release.countDown();
            executor.shutdown();
            assertTrue(executor.awaitTermination(15, TimeUnit.SECONDS));
            jdbc.update("delete from log_ticket_proposals where id = ?", proposal);
            jdbc.update("delete from log_analyses where event_id = ?", id);
            jdbc.update("delete from log_events where id = ?", id);
        }
    }
}
