package com.devsphere.backend.dto;

import com.devsphere.backend.util.PageRequest;
import com.devsphere.backend.domain.IssuePriority;
import com.devsphere.backend.domain.IssueStatus;
import com.devsphere.backend.domain.IssueType;
import com.devsphere.backend.domain.ProjectStatus;
import com.devsphere.backend.domain.ProfileVisibility;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record ErrorResponse(
            Instant timestamp,
            int status,
            String error,
            String message,
            String path,
            Map<String, String> fieldErrors
    ) {
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <T> PageResponse<T> of(List<T> content, PageRequest request, long total) {
            int pages = total == 0 ? 0 : (int) Math.ceil((double) total / request.size());
            return new PageResponse<>(List.copyOf(content), request.page(), request.size(), total, pages);
        }
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(min = 3, max = 30) String username,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotBlank @Size(min = 8, max = 128) String confirmPassword,
            @Size(max = 4000) String skills
    ) {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 254) String usernameOrEmail,
            @NotBlank @Size(max = 128) String password
    ) {
    }

    public record UserResponse(long id, String fullName, String username, String email, String skills) {
    }

    public record ProfileResponse(
            long id,
            String fullName,
            String username,
            String email,
            String professionalHeadline,
            String biography,
            String skills,
            String githubUrl,
            String linkedinUrl,
            String portfolioUrl,
            ProfileVisibility visibility,
            int completionPercentage,
            List<String> completedFields,
            List<String> missingFields
    ) {
    }

    public record PublicProfileResponse(
            String fullName,
            String username,
            String professionalHeadline,
            String biography,
            String skills,
            String githubUrl,
            String linkedinUrl,
            String portfolioUrl
    ) {
    }

    public record ProfileUpdateRequest(
            @NotBlank @Size(max = 150) String fullName,
            @Size(max = 180) String professionalHeadline,
            @Size(max = 10000) String biography,
            @Size(max = 4000) String skills,
            @Size(max = 500) String githubUrl,
            @Size(max = 500) String linkedinUrl,
            @Size(max = 500) String portfolioUrl,
            @NotNull ProfileVisibility visibility
    ) {
    }

    public record SkillsRequest(@Size(max = 4000) String skills) {
    }

    public record SkillsResponse(String skills) {
    }

    public record ProjectRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 5000) String description,
            @Size(max = 100) String category,
            @Size(max = 4000) String technologies,
            @Size(max = 500) String githubUrl,
            @NotNull ProjectStatus status
    ) {
    }

    public record ProjectResponse(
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
            java.time.LocalDateTime createdAt,
            java.time.LocalDateTime updatedAt
    ) {
    }

    public record AddMemberRequest(@NotBlank @Size(max = 254) String usernameOrEmail) {
    }

    public record MemberResponse(long id, String fullName, String username, String role, java.time.LocalDateTime joinedAt) {
    }

    public record ProjectFileResponse(
            long id,
            long projectId,
            String originalName,
            long fileSize,
            String fileExtension,
            String description,
            long uploadedBy,
            String uploaderUsername,
            java.time.LocalDateTime uploadedAt
    ) {
    }

    public record FileMetadataRequest(
            @NotBlank @Size(max = 255) String originalName,
            @Size(max = 1000) String description
    ) {
    }

    public record IssueRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 10000) String description,
            @NotNull IssueType issueType,
            @NotNull IssuePriority priority,
            @NotNull IssueStatus status,
            Long assigneeId,
            LocalDate dueDate
    ) {
    }

    public record IssuePatchRequest(
            @Size(min = 1, max = 200) String title,
            @Size(max = 10000) String description,
            Boolean clearDescription,
            IssueType issueType,
            IssuePriority priority,
            IssueStatus status,
            Long assigneeId,
            Boolean clearAssignee,
            LocalDate dueDate,
            Boolean clearDueDate
    ) {
        @AssertTrue(message = "At least one issue field must be provided.")
        public boolean hasChanges() {
            return title != null || description != null || Boolean.TRUE.equals(clearDescription)
                    || issueType != null || priority != null || status != null || assigneeId != null
                    || Boolean.TRUE.equals(clearAssignee) || dueDate != null || Boolean.TRUE.equals(clearDueDate);
        }
    }

    public record IssueResponse(
            long id,
            long projectId,
            String projectName,
            String title,
            String description,
            IssueType issueType,
            IssuePriority priority,
            IssueStatus status,
            long reporterId,
            String reporterUsername,
            Long assigneeId,
            String assigneeUsername,
            LocalDate dueDate,
            java.time.LocalDateTime createdAt,
            java.time.LocalDateTime updatedAt
    ) {
    }

    public record CommentRequest(@NotBlank @Size(max = 4000) String comment) {
    }

    public record CommentResponse(
            long id,
            long userId,
            String username,
            String comment,
            java.time.LocalDateTime createdAt
    ) {
    }

    public record IssueActivityResponse(
            long id,
            long userId,
            String username,
            String actionType,
            String oldValue,
            String newValue,
            java.time.LocalDateTime createdAt
    ) {
    }

    public record ContributionSummaryResponse(int totalPoints, int activityCount, Map<String, Integer> breakdown) {
    }

    public record ContributionActivityResponse(
            long id,
            String activityType,
            int points,
            java.time.LocalDateTime createdAt,
            Long projectId,
            Long issueId
    ) {
    }

    public record ContributionDayResponse(LocalDate date, int activityCount, int totalPoints, List<String> activityTypes) {
    }

    public record LeaderboardResponse(int rank, String fullName, String username, int score, int activityCount) {
    }

    public record ProjectAnalyticsResponse(
            long projectId,
            int activityCount,
            int contributorCount,
            int issuesCreated,
            int issuesResolved,
            String mostActiveMember
    ) {
    }
}
