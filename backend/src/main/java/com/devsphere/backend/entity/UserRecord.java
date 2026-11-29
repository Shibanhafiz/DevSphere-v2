package com.devsphere.backend.entity;

import com.devsphere.backend.domain.ProfileVisibility;

import java.time.LocalDateTime;

public record UserRecord(
        long id,
        String fullName,
        String username,
        String email,
        String passwordHash,
        String skills,
        String professionalHeadline,
        String biography,
        String githubUrl,
        String linkedinUrl,
        String portfolioUrl,
        ProfileVisibility visibility,
        LocalDateTime createdAt
) {
}
