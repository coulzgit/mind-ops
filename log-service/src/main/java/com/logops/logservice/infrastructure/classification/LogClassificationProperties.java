package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.domain.enums.IncidentFamily;
import com.logops.logservice.domain.enums.IncidentSeverity;
import com.logops.logservice.domain.enums.LogLevel;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Validated
@ConfigurationProperties(prefix = "mindops.log-analysis")
public class LogClassificationProperties {

    private Map<IncidentFamily, List<String>> rules = new EnumMap<>(IncidentFamily.class);

    private List<IncidentFamily> priority = List.of(
            IncidentFamily.SECURITY,
            IncidentFamily.TIMEOUT,
            IncidentFamily.CONNECTION,
            IncidentFamily.RESOURCE,
            IncidentFamily.DATABASE,
            IncidentFamily.APPLICATION);

    private Map<LogLevel, IncidentSeverity> severities = defaultSeverities();

    public Map<IncidentFamily, List<String>> getRules() {
        return rules;
    }

    public void setRules(Map<IncidentFamily, List<String>> rules) {
        this.rules = rules;
    }

    public List<IncidentFamily> getPriority() {
        return priority;
    }

    public void setPriority(List<IncidentFamily> priority) {
        this.priority = priority == null ? List.of() : List.copyOf(priority);
    }

    public Map<LogLevel, IncidentSeverity> getSeverities() {
        return severities;
    }

    public void setSeverities(Map<LogLevel, IncidentSeverity> severities) {
        this.severities = severities == null
                ? defaultSeverities()
                : Map.copyOf(severities);
    }

    private static Map<LogLevel, IncidentSeverity> defaultSeverities() {
        Map<LogLevel, IncidentSeverity> severities = new EnumMap<>(LogLevel.class);
        severities.put(LogLevel.FATAL, IncidentSeverity.CRITICAL);
        severities.put(LogLevel.ERROR, IncidentSeverity.HIGH);
        severities.put(LogLevel.WARN, IncidentSeverity.MEDIUM);
        severities.put(LogLevel.INFO, IncidentSeverity.LOW);
        severities.put(LogLevel.DEBUG, IncidentSeverity.LOW);
        severities.put(LogLevel.TRACE, IncidentSeverity.LOW);
        return Map.copyOf(severities);
    }
}
