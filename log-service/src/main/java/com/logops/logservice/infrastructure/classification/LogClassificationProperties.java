package com.logops.logservice.infrastructure.classification;

import com.logops.logservice.domain.enums.IncidentFamily;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotEmpty;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Validated
@ConfigurationProperties(prefix = "mindops.log-analysis")
public class LogClassificationProperties {

    @NotEmpty
    private Map<IncidentFamily, List<String>> rules = new EnumMap<>(IncidentFamily.class);

    public Map<IncidentFamily, List<String>> getRules() {
        return rules;
    }

    public void setRules(Map<IncidentFamily, List<String>> rules) {
        this.rules = rules;
    }
}
