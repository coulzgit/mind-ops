package com.logops.coreservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationProfilesTest {

    @Test
    void devProfileLoadsItsDataSource() {
        try (ConfigurableApplicationContext context = runWithProfile("dev", Map.of())) {
            assertEquals("jdbc:h2:mem:mindops-dev", context.getEnvironment().getProperty("spring.datasource.url"));
            assertEquals("true", context.getEnvironment().getProperty("springdoc.api-docs.enabled"));
            assertEquals("true", context.getEnvironment().getProperty("springdoc.swagger-ui.enabled"));
        }
    }

    @Test
    void testProfileLoadsItsDataSource() {
        try (ConfigurableApplicationContext context = runWithProfile("test", Map.of())) {
            assertTrue(context.getEnvironment().getProperty("spring.datasource.url").startsWith("jdbc:h2:mem:mindops-test-"));
            assertEquals("false", context.getEnvironment().getProperty("springdoc.api-docs.enabled"));
            assertEquals("false", context.getEnvironment().getProperty("springdoc.swagger-ui.enabled"));
        }
    }

    @Test
    void prodProfileLoadsSuppliedValues() {
        try (ConfigurableApplicationContext context = runWithProfile("prod", Map.of(
                "MINDOPS_DB_URL", "jdbc:h2:mem:mindops-prod-test",
                "MINDOPS_DB_USERNAME", "sa",
                "MINDOPS_DB_PASSWORD", "test-only",
                "MINDOPS_FLYWAY_USERNAME", "flyway",
                "MINDOPS_FLYWAY_PASSWORD", "migration-only",
                "spring.flyway.enabled", "false"))) {
            assertEquals("jdbc:h2:mem:mindops-prod-test", context.getEnvironment().getProperty("spring.datasource.url"));
            assertEquals("none", context.getEnvironment().getProperty("spring.jpa.hibernate.ddl-auto"));
            assertEquals("jdbc:h2:mem:mindops-prod-test",
                    context.getEnvironment().getProperty("spring.flyway.url"));
            assertEquals("flyway", context.getEnvironment().getProperty("spring.flyway.user"));
            assertEquals("migration-only", context.getEnvironment().getProperty("spring.flyway.password"));
            assertEquals("false", context.getEnvironment().getProperty("springdoc.api-docs.enabled"));
            assertEquals("false", context.getEnvironment().getProperty("springdoc.swagger-ui.enabled"));
        }
    }

    @Test
    void apiDocumentationCanBeExplicitlyEnabledOrDisabled() {
        for (String profile : new String[] {"dev", "test"}) {
            String enabled = profile.equals("dev") ? "false" : "true";
            try (ConfigurableApplicationContext context =
                         runWithProfile(profile, Map.of("MINDOPS_API_DOCS_ENABLED", enabled))) {
                assertEquals(enabled, context.getEnvironment().getProperty("springdoc.api-docs.enabled"));
                assertEquals(enabled, context.getEnvironment().getProperty("springdoc.swagger-ui.enabled"));
            }
        }
    }

    @Test
    void prodProfileRejectsEachMissingRequiredValue() {
        Map<String, Object> defaults = Map.of(
                "MINDOPS_DB_URL", "jdbc:h2:mem:mindops-prod-test",
                "MINDOPS_DB_USERNAME", "sa",
                "MINDOPS_DB_PASSWORD", "test-only",
                "MINDOPS_FLYWAY_USERNAME", "flyway",
                "MINDOPS_FLYWAY_PASSWORD", "migration-only");
        for (String missing : defaults.keySet()) {
            Map<String, Object> values = new HashMap<>(defaults);
            values.remove(missing);
            IllegalStateException failure = assertThrows(IllegalStateException.class, () -> runWithProfile("prod", values));
            assertTrue(failure.getMessage().contains(missing));
            values.put(missing, " ");
            failure = assertThrows(IllegalStateException.class, () -> runWithProfile("prod", values));
            assertTrue(failure.getMessage().contains(missing));
        }
    }

    @Test
    void prodProfileCannotBeCombinedWithDevOrTest() {
        for (String other : new String[] {"dev", "test"}) {
            IllegalStateException failure = assertThrows(IllegalStateException.class,
                    () -> runWithProfile("prod," + other, Map.of()));
            assertTrue(failure.getMessage().contains("cannot be combined"));
        }
    }

    @Test
    void prodProfileRejectsSharedApplicationAndFlywayUsers() {
        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                () -> runWithProfile("prod", Map.of(
                        "MINDOPS_DB_URL", "jdbc:h2:mem:mindops-prod-test",
                        "MINDOPS_DB_USERNAME", "shared",
                        "MINDOPS_DB_PASSWORD", "test-only",
                        "MINDOPS_FLYWAY_USERNAME", "shared",
                        "MINDOPS_FLYWAY_PASSWORD", "migration-only")));

        assertTrue(failure.getMessage().contains("distinct"));
    }

    private ConfigurableApplicationContext runWithProfile(String profile, Map<String, Object> values) {
        SpringApplication application = new SpringApplication(CoreServiceApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setAdditionalProfiles(profile.split(","));
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        application.setEnvironment(environment);
        application.addInitializers(context -> context.getEnvironment().getPropertySources()
                .addFirst(new MapPropertySource("profile-test", values)));
        return application.run();
    }
}
