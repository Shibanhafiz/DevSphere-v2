package com.devsphere.backend.service;

import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.dto.ApiDtos.AddMemberRequest;
import com.devsphere.backend.dto.ApiDtos.MemberResponse;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.dto.ApiDtos.ProjectRequest;
import com.devsphere.backend.dto.ApiDtos.ProjectResponse;
import com.devsphere.backend.entity.ProjectRecord;
import com.devsphere.backend.exception.ApiException;
import com.devsphere.backend.repository.ProjectRepository;
import com.devsphere.backend.util.PageRequest;
import com.devsphere.backend.domain.ProjectStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

@Service
public class ProjectService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProjectService.class);
    private final ProjectRepository projects;
    private final ContributionService contributions;
    private final DatabaseAccessGuard databaseGuard;
    private final FileStorageService storage;

    public ProjectService(ProjectRepository projects, ContributionService contributions,
                          DatabaseAccessGuard databaseGuard, FileStorageService storage) {
        this.projects = projects;
        this.contributions = contributions;
        this.databaseGuard = databaseGuard;
        this.storage = storage;
    }

    public PageResponse<ProjectResponse> list(long userId, PageRequest page) {
        databaseGuard.requireConfigured();
        return PageResponse.of(projects.findForMember(userId, page.size(), page.offset()).stream()
                .map(this::response).toList(), page, projects.countForMember(userId));
    }

    public ProjectResponse get(long projectId, long userId) {
        databaseGuard.requireConfigured();
        return response(requireMemberProject(projectId, userId));
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request, long ownerId) {
        databaseGuard.requireConfigured();
        validateGithubUrl(request.githubUrl());
        long id = projects.create(ownerId, request.name().trim(), request.description(), request.category(),
                request.technologies(), request.githubUrl(), request.status());
        contributions.projectCreated(ownerId, id);
        return response(requireMemberProject(id, ownerId));
    }

    @Transactional
    public ProjectResponse update(long projectId, ProjectRequest request, long actorId) {
        databaseGuard.requireConfigured();
        ProjectRecord existing = requireOwnerProject(projectId, actorId);
        validateGithubUrl(request.githubUrl());
        projects.update(projectId, request.name().trim(), request.description(), request.category(),
                request.technologies(), request.githubUrl(), request.status());
        if (existing.status() != ProjectStatus.COMPLETED && request.status() == ProjectStatus.COMPLETED) {
            contributions.projectCompleted(actorId, projectId);
        }
        return response(requireMemberProject(projectId, actorId));
    }

    @Transactional
    public void delete(long projectId, long actorId) {
        databaseGuard.requireConfigured();
        requireOwnerProject(projectId, actorId);
        FileStorageService.StagedDirectory staged = storage.stageProjectDirectoryDeletion(projectId);
        if (staged != null) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        storage.finishStagedDeletion(staged);
                    } catch (RuntimeException exception) {
                        LOGGER.error("Project {} was deleted but staged file cleanup failed at {}.",
                                projectId, staged.staged(), exception);
                    }
                }

                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        try {
                            storage.restoreStagedDirectory(staged);
                        } catch (RuntimeException exception) {
                            LOGGER.error("Could not restore staged project files after rollback for project {}.",
                                    projectId, exception);
                        }
                    }
                }
            });
        }
        projects.detachContributions(projectId);
        projects.delete(projectId);
    }

    public List<MemberResponse> members(long projectId, long actorId) {
        databaseGuard.requireConfigured();
        requireMemberProject(projectId, actorId);
        return projects.findMembers(projectId);
    }

    @Transactional
    public MemberResponse addMember(long projectId, AddMemberRequest request, long actorId) {
        databaseGuard.requireConfigured();
        requireOwnerProject(projectId, actorId);
        long memberId = projects.findUserId(request.usernameOrEmail())
                .orElseThrow(() -> ApiException.notFound("User was not found."));
        try {
            projects.addMember(projectId, memberId);
        } catch (DuplicateKeyException exception) {
            throw ApiException.conflict("That user is already a project member.");
        }
        return projects.findMembers(projectId).stream().filter(member -> member.id() == memberId)
                .findFirst().orElseThrow(() -> new IllegalStateException("Added project member could not be loaded."));
    }

    @Transactional
    public void removeMember(long projectId, long memberId, long actorId) {
        databaseGuard.requireConfigured();
        requireOwnerProject(projectId, actorId);
        if (memberId == actorId) {
            throw ApiException.conflict("The project owner cannot remove themselves.");
        }
        if (!projects.removeMember(projectId, memberId)) {
            throw ApiException.notFound("Project member was not found.");
        }
    }

    private ProjectRecord requireMemberProject(long projectId, long userId) {
        return projects.findForMember(projectId, userId)
                .orElseThrow(() -> ApiException.notFound("Project was not found."));
    }

    private ProjectRecord requireOwnerProject(long projectId, long userId) {
        if (!projects.isOwner(projectId, userId)) {
            if (!projects.exists(projectId)) throw ApiException.notFound("Project was not found.");
            throw ApiException.forbidden("Only the project owner can perform this action.");
        }
        return projects.findById(projectId).orElseThrow(() -> ApiException.notFound("Project was not found."));
    }

    private ProjectResponse response(ProjectRecord project) {
        return new ProjectResponse(project.id(), project.name(), project.description(), project.category(),
                project.technologies(), project.githubUrl(), project.ownerId(), project.ownerUsername(),
                project.status(), project.memberCount(), project.createdAt(), project.updatedAt());
    }

    private void validateGithubUrl(String value) {
        if (value == null || value.isBlank()) return;
        try {
            URI uri = new URI(value.trim());
            String scheme = uri.getScheme();
            if (uri.getHost() == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException("GitHub URL must be a valid HTTP or HTTPS URL.");
            }
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("GitHub URL must be a valid HTTP or HTTPS URL.");
        }
    }
}
