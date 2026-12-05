package com.logops.logservice.infrastructure.collector;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(LogCollectorProperties.class)
public class LogCollectorConfiguration {

    @Bean
    LogEventMapper logEventMapper() {
        return new LogEventMapper();
    }
}
