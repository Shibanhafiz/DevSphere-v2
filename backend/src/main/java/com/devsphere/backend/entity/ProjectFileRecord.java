package com.devsphere.backend.entity;

import java.time.LocalDateTime;

public record ProjectFileRecord(
        long id,
        long projectId,
        String originalName,
        String storedName,
        String relativePath,
        long fileSize,
        String fileExtension,
        String description,
        long uploadedBy,
        String uploaderUsername,
        LocalDateTime uploadedAt
) {
}
