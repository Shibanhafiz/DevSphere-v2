package com.devsphere.backend.config;

import com.devsphere.backend.exception.ApiException;
import org.springframework.stereotype.Component;

@Component
public class DatabaseAccessGuard {
    public void requireConfigured() {
        if (missing("DEVSPHERE_DB_USER") || missing("DEVSPHERE_DB_PASSWORD")) {
            throw ApiException.unavailable(
                    "Database configuration is missing. Set DEVSPHERE_DB_USER and DEVSPHERE_DB_PASSWORD."
            );
        }
    }

    private boolean missing(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank();
    }
}
