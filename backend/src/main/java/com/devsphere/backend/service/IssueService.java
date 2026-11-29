package com.devsphere.backend.service;

import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.dto.ApiDtos.CommentRequest;
import com.devsphere.backend.dto.ApiDtos.CommentResponse;
import com.devsphere.backend.dto.ApiDtos.IssueActivityResponse;
import com.devsphere.backend.dto.ApiDtos.IssueRequest;
import com.devsphere.backend.dto.ApiDtos.IssuePatchRequest;
import com.devsphere.backend.dto.ApiDtos.IssueResponse;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.entity.IssueRecord;
import com.devsphere.backend.exception.ApiException;
import com.devsphere.backend.repository.IssueRepository;
import com.devsphere.backend.repository.ProjectRepository;
import com.devsphere.backend.util.PageRequest;
import com.devsphere.backend.domain.IssuePriority;
import com.devsphere.backend.domain.IssueStatus;
import com.devsphere.backend.domain.IssueType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class IssueService {
    private static final Map<IssueStatus, List<IssueStatus>> TRANSITIONS = Map.of(
            IssueStatus.OPEN, List.of(IssueStatus.IN_PROGRESS),
            IssueStatus.IN_PROGRESS, List.of(IssueStatus.OPEN, IssueStatus.RESOLVED),
            IssueStatus.RESOLVED, List.of(IssueStatus.OPEN, IssueStatus.CLOSED),
            IssueStatus.CLOSED, List.of(IssueStatus.OPEN)
    );

    private final IssueRepository issues;
    private final ProjectRepository projects;
    private final ContributionService contributions;
    private final DatabaseAccessGuard databaseGuard;

    public IssueService(IssueRepository issues, ProjectRepository projects, ContributionService contributions,
                        DatabaseAccessGuard databaseGuard) {
        this.issues = issues;
        this.projects = projects;
        this.contributions = contributions;
        this.databaseGuard = databaseGuard;
    }

    public PageResponse<IssueResponse> list(long userId, String search, IssueStatus status,
                                            IssuePriority priority, IssueType type, Long assigneeId,
                                            PageRequest page) {
        databaseGuard.requireConfigured();
        return PageResponse.of(issues.findForUser(userId, search, status, priority, type, assigneeId,
                page.size(), page.offset()).stream().map(this::response).toList(),
                page, issues.countForUser(userId, search, status, priority, type, assigneeId));
    }

    public PageResponse<IssueResponse> listProject(long projectId, long userId, PageRequest page) {
        databaseGuard.requireConfigured();
        requireProjectMember(projectId, userId);
        return PageResponse.of(issues.findForProject(userId, projectId, page.size(), page.offset())
                .stream().map(this::response).toList(), page, issues.countForProject(userId, projectId));
    }

    public IssueResponse get(long issueId, long userId) {
        databaseGuard.requireConfigured();
        return response(requireIssue(issueId, userId));
    }

    @Transactional
    public IssueResponse create(long projectId, IssueRequest request, long actorId) {
        databaseGuard.requireConfigured();
        requireProjectMember(projectId, actorId);
        validateAssignee(projectId, request.assigneeId());
        long id = issues.create(actorId, projectId, request.title().trim(), request.description(),
                request.issueType(), request.priority(), request.status(), request.assigneeId(), request.dueDate());
        contributions.issueCreated(actorId, projectId, id);
        return response(requireIssue(id, actorId));
    }

    @Transactional
    public IssueResponse update(long issueId, IssuePatchRequest request, long actorId) {
        databaseGuard.requireConfigured();
        IssueRecord existing = requireIssue(issueId, actorId);
        if (request.title() != null && request.title().isBlank()) {
            throw ApiException.badRequest("Issue title cannot be blank.");
        }
        String title = request.title() == null ? existing.title() : request.title().trim();
        String description = Boolean.TRUE.equals(request.clearDescription()) ? null
                : request.description() == null ? existing.description() : request.description();
        IssueType type = request.issueType() == null ? existing.issueType() : request.issueType();
        IssuePriority priority = request.priority() == null ? existing.priority() : request.priority();
        IssueStatus status = request.status() == null ? existing.status() : request.status();
        Long assigneeId = Boolean.TRUE.equals(request.clearAssignee()) ? null
                : request.assigneeId() == null ? existing.assigneeId() : request.assigneeId();
        LocalDate dueDate = Boolean.TRUE.equals(request.clearDueDate()) ? null
                : request.dueDate() == null ? existing.dueDate() : request.dueDate();
        if (Boolean.TRUE.equals(request.clearDescription()) && request.description() != null
                || Boolean.TRUE.equals(request.clearAssignee()) && request.assigneeId() != null
                || Boolean.TRUE.equals(request.clearDueDate()) && request.dueDate() != null) {
            throw ApiException.badRequest("A field cannot be supplied together with its clear flag.");
        }
        validateTransition(existing.status(), status);
        boolean assigneeChanged = Boolean.TRUE.equals(request.clearAssignee()) || request.assigneeId() != null;
        if (assigneeChanged) validateAssignee(existing.projectId(), assigneeId);
        issues.update(issueId, actorId, existing, title, description, type, priority, status, assigneeId, dueDate);
        if (existing.status() != status) {
            contributions.issueStatusChanged(actorId, existing.projectId(), issueId, status);
        }
        return response(requireIssue(issueId, actorId));
    }

    public List<CommentResponse> comments(long issueId, long actorId) {
        databaseGuard.requireConfigured();
        requireIssue(issueId, actorId);
        return issues.comments(issueId);
    }

    @Transactional
    public CommentResponse addComment(long issueId, CommentRequest request, long actorId) {
        databaseGuard.requireConfigured();
        IssueRecord issue = requireIssue(issueId, actorId);
        long id = issues.addComment(issueId, actorId, request.comment().trim());
        contributions.commentAdded(actorId, issue.projectId(), issueId, id);
        return issues.comments(issueId).stream().filter(comment -> comment.id() == id)
                .findFirst().orElseThrow(() -> new IllegalStateException("Created comment could not be loaded."));
    }

    public List<IssueActivityResponse> activities(long issueId, long actorId) {
        databaseGuard.requireConfigured();
        requireIssue(issueId, actorId);
        return issues.activities(issueId);
    }

    private IssueRecord requireIssue(long issueId, long userId) {
        return issues.findById(userId, issueId)
                .orElseThrow(() -> ApiException.notFound("Issue was not found."));
    }

    private void requireProjectMember(long projectId, long userId) {
        if (!projects.isMember(projectId, userId)) throw ApiException.notFound("Project was not found.");
    }

    private void validateAssignee(long projectId, Long assigneeId) {
        if (assigneeId != null && !projects.isMember(projectId, assigneeId)) {
            throw ApiException.badRequest("Issue assignee must be a member of the project.");
        }
    }

    private void validateTransition(IssueStatus oldStatus, IssueStatus newStatus) {
        if (oldStatus != newStatus && !TRANSITIONS.get(oldStatus).contains(newStatus)) {
            throw ApiException.badRequest("Issue status transition from " + oldStatus + " to " + newStatus + " is not allowed.");
        }
    }

    private IssueResponse response(IssueRecord issue) {
        return new IssueResponse(issue.id(), issue.projectId(), issue.projectName(), issue.title(),
                issue.description(), issue.issueType(), issue.priority(), issue.status(), issue.reporterId(),
                issue.reporterUsername(), issue.assigneeId(), issue.assigneeUsername(), issue.dueDate(),
                issue.createdAt(), issue.updatedAt());
    }
}
