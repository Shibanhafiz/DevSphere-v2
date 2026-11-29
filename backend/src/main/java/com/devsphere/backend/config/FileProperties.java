package com.devsphere.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devsphere.files")
public record FileProperties(long maxSizeMb) {
    public FileProperties {
        if (maxSizeMb < 1 || maxSizeMb > 1024) {
            throw new IllegalArgumentException("DEVSPHERE_MAX_FILE_SIZE_MB must be between 1 and 1024.");
        }
    }
}
