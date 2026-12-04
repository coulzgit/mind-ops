package com.logops.coreservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {
        "com.logops.coreservice",
        "com.logops.logservice"
})
@EntityScan(basePackages = "com.logops.logservice.infrastructure.persistence.entity")
@EnableJpaRepositories(basePackages =
        "com.logops.logservice.infrastructure.persistence.repository")
public class CoreServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoreServiceApplication.class, args);
    }

}
