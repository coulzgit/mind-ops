package com.logops.logservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = LogServiceApplicationTests.TestConfiguration.class)
class LogServiceApplicationTests {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class TestConfiguration {
    }

    @Test
    void contextLoads() {
    }

}
