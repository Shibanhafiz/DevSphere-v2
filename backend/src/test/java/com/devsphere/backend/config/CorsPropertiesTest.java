package com.devsphere.backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class CorsPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfiguration.class)
            .withPropertyValues(
                    "devsphere.cors.allowed-origins[0]=http://localhost:3000",
                    "devsphere.cors.allowed-origins[1]=http://127.0.0.1:3000");

    @Test
    void bindsAllowedOriginsFromEnvironmentBackedProperties() {
        contextRunner.run(context -> {
            CorsProperties properties = context.getBean(CorsProperties.class);
            assertThat(properties.allowedOrigins()).containsExactly("http://localhost:3000", "http://127.0.0.1:3000");
        });
    }

    @Configuration
    @EnableConfigurationProperties(CorsProperties.class)
    static class TestConfiguration {
    }
}
