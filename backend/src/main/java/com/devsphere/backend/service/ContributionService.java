package com.devsphere.backend.service;

import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.dto.ApiDtos.ContributionActivityResponse;
import com.devsphere.backend.dto.ApiDtos.ContributionDayResponse;
import com.devsphere.backend.dto.ApiDtos.ContributionSummaryResponse;
import com.devsphere.backend.dto.ApiDtos.LeaderboardResponse;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.dto.ApiDtos.ProjectAnalyticsResponse;
import com.devsphere.backend.exception.ApiException;
import com.devsphere.backend.repository.ContributionRepository;
import com.devsphere.backend.repository.ProjectRepository;
import com.devsphere.backend.util.PageRequest;
import com.devsphere.backend.domain.IssueStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ContributionService {
    private final ContributionRepository contributions;
    private final ProjectRepository projects;
    private final DatabaseAccessGuard databaseGuard;

    public ContributionService(ContributionRepository contributions, ProjectRepository projects,
                               DatabaseAccessGuard databaseGuard) {
        this.contributions = contributions;
        this.projects = projects;
        this.databaseGuard = databaseGuard;
    }

    @Transactional
    public void projectCreated(long userId, long projectId) {
        contributions.record(userId, projectId, null, "PROJECT_CREATED", "project-created:" + projectId);
    }

    @Transactional
    public void projectCompleted(long userId, long projectId) {
        contributions.record(userId, projectId, null, "PROJECT_COMPLETED", "project-completed:" + projectId);
    }

    @Transactional
    public void issueCreated(long userId, long projectId, long issueId) {
        contributions.record(userId, projectId, issueId, "ISSUE_CREATED", "issue-created:" + issueId);
    }

    @Transactional
    public void issueStatusChanged(long userId, long projectId, long issueId, IssueStatus status) {
        contributions.record(userId, projectId, issueId, "ISSUE_STATUS_CHANGED",
                "issue-status:" + issueId + ":" + status);
        if (status == IssueStatus.RESOLVED) {
            contributions.record(userId, projectId, issueId, "ISSUE_RESOLVED", "issue-resolved:" + issueId);
        }
        if (status == IssueStatus.CLOSED) {
            contributions.record(userId, projectId, issueId, "ISSUE_CLOSED", "issue-closed:" + issueId);
        }
    }

    @Transactional
    public void commentAdded(long userId, long projectId, long issueId, long commentId) {
        contributions.record(userId, projectId, issueId, "COMMENT_ADDED", "comment:" + commentId);
    }

    public ContributionSummaryResponse summary(long userId) {
        databaseGuard.requireConfigured();
        return contributions.summary(userId);
    }

    public List<ContributionActivityResponse> recent(long userId) {
        databaseGuard.requireConfigured();
        return contributions.recent(userId, 20);
    }

    public List<ContributionDayResponse> heatmap(long userId, LocalDate from, LocalDate toExclusive) {
        databaseGuard.requireConfigured();
        if (from == null || toExclusive == null || !from.isBefore(toExclusive)) {
            throw new IllegalArgumentException("The heatmap range must have a start date before its exclusive end date.");
        }
        if (toExclusive.isAfter(from.plusDays(366))) {
            throw new IllegalArgumentException("Heatmap ranges cannot exceed 366 days.");
        }
        return contributions.heatmap(userId, from, toExclusive);
    }

    public PageResponse<LeaderboardResponse> leaderboard(Long projectId, long viewerId, PageRequest page) {
        databaseGuard.requireConfigured();
        if (projectId != null && !projects.isMember(projectId, viewerId)) {
            throw ApiException.notFound("Project was not found.");
        }
        long total = contributions.leaderboardCount(projectId, viewerId);
        return PageResponse.of(contributions.leaderboard(projectId, viewerId, page), page, total);
    }

    public ProjectAnalyticsResponse analytics(long projectId, long viewerId) {
        databaseGuard.requireConfigured();
        if (!projects.isMember(projectId, viewerId)) throw ApiException.notFound("Project was not found.");
        Map<String, Object> row = contributions.analytics(projectId, viewerId).getFirst();
        return new ProjectAnalyticsResponse(projectId, number(row, "activity_count"),
                number(row, "contributor_count"), number(row, "issues_created"),
                number(row, "issues_resolved"), (String) row.get("most_active_member"));
    }

    private int number(Map<String, Object> row, String name) {
        Object value = row.get(name);
        return value instanceof Number number ? number.intValue() : 0;
    }
}
