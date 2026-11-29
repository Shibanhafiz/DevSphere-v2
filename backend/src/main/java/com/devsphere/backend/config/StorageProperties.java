package com.devsphere.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "devsphere.storage")
public record StorageProperties(Path root) {
}
