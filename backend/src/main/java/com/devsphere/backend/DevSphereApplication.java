package com.devsphere.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DevSphereApplication {
    public static void main(String[] args) {
        SpringApplication.run(DevSphereApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void reportMissingDatabaseConfiguration() {
        if (isMissing("DEVSPHERE_DB_USER") || isMissing("DEVSPHERE_DB_PASSWORD")) {
            System.err.println("DevSphere backend started without database credentials. Data APIs return 503 until DEVSPHERE_DB_USER and DEVSPHERE_DB_PASSWORD are configured.");
        }
    }

    private boolean isMissing(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank();
    }
}
