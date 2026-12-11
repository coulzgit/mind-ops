package com.logops.coreservice;

import com.mindops.ragservice.infrastructure.config.RagIngestionConfiguration;
import com.mindops.ragservice.infrastructure.config.RagIndexingConfiguration;
import com.mindops.ragservice.infrastructure.config.RagDatabaseConfiguration;
import com.mindops.ragservice.infrastructure.config.RagEmbeddingConfiguration;
import com.mindops.ragservice.infrastructure.config.RagGenerationConfiguration;
import com.mindops.ragservice.infrastructure.config.RagSearchConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.context.annotation.Import;

@SpringBootApplication(scanBasePackages = {
        "com.logops.coreservice",
        "com.logops.logservice"
})
@EntityScan(basePackages = "com.logops.logservice.infrastructure.persistence.entity")
@EnableJpaRepositories(basePackages =
        "com.logops.logservice.infrastructure.persistence.repository")
@Import({RagIngestionConfiguration.class, RagIndexingConfiguration.class, RagSearchConfiguration.class,
        RagDatabaseConfiguration.class, RagEmbeddingConfiguration.class, RagGenerationConfiguration.class})
public class CoreServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoreServiceApplication.class, args);
    }

}
