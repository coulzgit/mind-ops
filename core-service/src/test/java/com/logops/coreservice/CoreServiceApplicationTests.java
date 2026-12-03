package com.logops.coreservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class CoreServiceApplicationTests {

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void contextLoads() {
    }

    @Test
    void jsonMapperRoundTripsJavaTime() {
        LocalDate date = LocalDate.of(2026, 12, 3);

        assertEquals(date, jsonMapper.readValue(jsonMapper.writeValueAsString(date), LocalDate.class));
    }

}
