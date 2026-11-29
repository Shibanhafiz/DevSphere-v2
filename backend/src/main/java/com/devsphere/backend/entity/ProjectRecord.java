package com.devsphere.backend.entity;

import com.devsphere.backend.domain.ProjectStatus;

import java.time.LocalDateTime;

public record ProjectRecord(
        long id,
        String name,
        String description,
        String category,
        String technologies,
        String githubUrl,
        long ownerId,
        String ownerUsername,
        ProjectStatus status,
        int memberCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
