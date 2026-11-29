package com.devsphere.backend.service;

import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.dto.ApiDtos.ProfileResponse;
import com.devsphere.backend.dto.ApiDtos.ProfileUpdateRequest;
import com.devsphere.backend.dto.ApiDtos.PublicProfileResponse;
import com.devsphere.backend.dto.ApiDtos.SkillsRequest;
import com.devsphere.backend.entity.UserRecord;
import com.devsphere.backend.exception.ApiException;
import com.devsphere.backend.repository.UserRepository;
import com.devsphere.backend.domain.ProfileVisibility;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProfileService {
    private final UserRepository users;
    private final DatabaseAccessGuard databaseGuard;

    public ProfileService(UserRepository users, DatabaseAccessGuard databaseGuard) {
        this.users = users;
        this.databaseGuard = databaseGuard;
    }

    public ProfileResponse getOwnProfile(long userId) {
        databaseGuard.requireConfigured();
        return toProfile(users.findById(userId).orElseThrow(() -> ApiException.notFound("Profile was not found.")));
    }

    @Transactional
    public ProfileResponse update(long userId, ProfileUpdateRequest request) {
        databaseGuard.requireConfigured();
        validateUrl(request.githubUrl(), "GitHub URL");
        validateUrl(request.linkedinUrl(), "LinkedIn URL");
        validateUrl(request.portfolioUrl(), "Portfolio URL");
        users.updateProfile(userId, request.fullName().trim(), request.professionalHeadline(),
                request.biography(), request.skills(), request.githubUrl(), request.linkedinUrl(),
                request.portfolioUrl(), request.visibility());
        return getOwnProfile(userId);
    }

    public String getSkills(long userId) {
        return getOwnProfile(userId).skills();
    }

    @Transactional
    public ProfileResponse updateSkills(long userId, SkillsRequest request) {
        databaseGuard.requireConfigured();
        users.updateSkills(userId, request.skills());
        return getOwnProfile(userId);
    }

    public PublicProfileResponse getPublicProfile(String username) {
        databaseGuard.requireConfigured();
        UserRecord user = users.findByUsername(username)
                .filter(record -> record.visibility() == ProfileVisibility.PUBLIC)
                .orElseThrow(() -> ApiException.notFound("Public profile was not found."));
        return new PublicProfileResponse(user.fullName(), user.username(), user.professionalHeadline(),
                user.biography(), user.skills(), user.githubUrl(), user.linkedinUrl(), user.portfolioUrl());
    }

    private ProfileResponse toProfile(UserRecord user) {
        List<String> completed = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        mark(completed, missing, "Full name", user.fullName());
        mark(completed, missing, "Username", user.username());
        mark(completed, missing, "Email", user.email());
        mark(completed, missing, "Professional headline", user.professionalHeadline());
        mark(completed, missing, "Biography", user.biography());
        mark(completed, missing, "Technical skills", user.skills());
        mark(completed, missing, "GitHub profile", user.githubUrl());
        mark(completed, missing, "LinkedIn profile", user.linkedinUrl());
        mark(completed, missing, "Portfolio", user.portfolioUrl());
        int percentage = (completed.size() * 100) / (completed.size() + missing.size());
        return new ProfileResponse(user.id(), user.fullName(), user.username(), user.email(),
                user.professionalHeadline(), user.biography(), user.skills(), user.githubUrl(),
                user.linkedinUrl(), user.portfolioUrl(), user.visibility(), percentage,
                List.copyOf(completed), List.copyOf(missing));
    }

    private void mark(List<String> completed, List<String> missing, String label, String value) {
        if (value != null && !value.isBlank()) completed.add(label); else missing.add(label);
    }

    private void validateUrl(String value, String label) {
        if (value == null || value.isBlank()) return;
        try {
            URI uri = new URI(value.trim());
            String scheme = uri.getScheme();
            if (uri.getHost() == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException(label + " must be a valid HTTP or HTTPS URL.");
            }
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException(label + " must be a valid HTTP or HTTPS URL.");
        }
    }
}
