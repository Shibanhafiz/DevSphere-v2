package com.devsphere.backend.service;

import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.dto.ApiDtos.FileMetadataRequest;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.dto.ApiDtos.ProjectFileResponse;
import com.devsphere.backend.entity.ProjectFileRecord;
import com.devsphere.backend.exception.ApiException;
import com.devsphere.backend.repository.ProjectFileRepository;
import com.devsphere.backend.repository.ProjectRepository;
import com.devsphere.backend.util.PageRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

@Service
public class ProjectFileService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProjectFileService.class);
    private final ProjectFileRepository files;
    private final ProjectRepository projects;
    private final FileStorageService storage;
    private final DatabaseAccessGuard databaseGuard;

    public ProjectFileService(ProjectFileRepository files, ProjectRepository projects,
                              FileStorageService storage, DatabaseAccessGuard databaseGuard) {
        this.files = files;
        this.projects = projects;
        this.storage = storage;
        this.databaseGuard = databaseGuard;
    }

    public PageResponse<ProjectFileResponse> list(long projectId, long userId, PageRequest page) {
        databaseGuard.requireConfigured();
        requireMember(projectId, userId);
        return PageResponse.of(files.list(projectId, page.size(), page.offset()).stream()
                .map(this::response).toList(), page, files.count(projectId));
    }

    public ProjectFileResponse get(long projectId, long fileId, long userId) {
        databaseGuard.requireConfigured();
        requireMember(projectId, userId);
        return response(requireFile(projectId, fileId));
    }

    @Transactional
    public ProjectFileResponse upload(long projectId, MultipartFile upload, String description, long userId) {
        databaseGuard.requireConfigured();
        requireMember(projectId, userId);
        FileStorageService.StoredFile stored = storage.store(projectId, upload);
        try {
            long id = files.insert(projectId, stored.originalName(), stored.storedName(), stored.relativePath(),
                    stored.size(), stored.extension(), description, userId);
            return response(requireFile(projectId, id));
        } catch (RuntimeException exception) {
            storage.delete(stored.relativePath());
            throw exception;
        }
    }

    public DownloadFile download(long projectId, long fileId, long userId) {
        databaseGuard.requireConfigured();
        requireMember(projectId, userId);
        ProjectFileRecord record = requireFile(projectId, fileId);
        return new DownloadFile(storage.existing(record.relativePath()), record.originalName());
    }

    @Transactional
    public ProjectFileResponse updateMetadata(long projectId, long fileId, FileMetadataRequest request, long userId) {
        databaseGuard.requireConfigured();
        ProjectFileRecord file = requireModifiable(projectId, fileId, userId);
        String name = storage.sanitizeName(request.originalName());
        String extension = storage.validatedExtension(name);
        files.updateMetadata(fileId, projectId, name, extension, request.description());
        return response(requireFile(projectId, fileId));
    }

    @Transactional
    public ProjectFileResponse replaceContent(long projectId, long fileId, MultipartFile upload,
                                              long userId) {
        databaseGuard.requireConfigured();
        ProjectFileRecord file = requireModifiable(projectId, fileId, userId);
        String name = storage.sanitizeName(upload.getOriginalFilename());
        String extension = storage.validatedExtension(name);
        FileStorageService.StagedReplacement replacement = storage.stageReplacement(file.relativePath(), upload);
        registerReplacementSynchronization(replacement, fileId);
        files.updateContentMetadata(fileId, projectId, name, replacement.size(), extension);
        return response(requireFile(projectId, fileId));
    }

    @Transactional
    public void delete(long projectId, long fileId, long userId) {
        databaseGuard.requireConfigured();
        ProjectFileRecord file = requireModifiable(projectId, fileId, userId);
        FileStorageService.StagedFileDeletion staged = storage.stageFileDeletion(file.relativePath());
        registerDeletionSynchronization(staged, fileId);
        if (!files.delete(fileId, projectId)) throw ApiException.notFound("Project file was not found.");
    }

    private ProjectFileRecord requireFile(long projectId, long fileId) {
        return files.find(fileId, projectId).orElseThrow(() -> ApiException.notFound("Project file was not found."));
    }

    private ProjectFileRecord requireModifiable(long projectId, long fileId, long userId) {
        if (!projects.isMember(projectId, userId)) throw ApiException.notFound("Project was not found.");
        ProjectFileRecord file = requireFile(projectId, fileId);
        if (!files.isOwnerOrUploader(file, userId, projects.findById(projectId)
                .orElseThrow(() -> ApiException.notFound("Project was not found.")).ownerId())) {
            throw ApiException.forbidden("Only the uploader or project owner can modify this file.");
        }
        return file;
    }

    private void requireMember(long projectId, long userId) {
        if (!projects.isMember(projectId, userId)) throw ApiException.notFound("Project was not found.");
    }

    private ProjectFileResponse response(ProjectFileRecord file) {
        return new ProjectFileResponse(file.id(), file.projectId(), file.originalName(), file.fileSize(),
                file.fileExtension(), file.description(), file.uploadedBy(), file.uploaderUsername(), file.uploadedAt());
    }

    private void registerDeletionSynchronization(FileStorageService.StagedFileDeletion staged, long fileId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    storage.finishStagedFileDeletion(staged);
                } catch (RuntimeException exception) {
                    LOGGER.error("File metadata {} was deleted but staged file cleanup failed at {}.",
                            fileId, staged.staged(), exception);
                }
            }

            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        storage.restoreStagedFileDeletion(staged);
                    } catch (RuntimeException exception) {
                        LOGGER.error("Could not restore file {} after the database transaction rolled back.",
                                fileId, exception);
                    }
                }
            }
        });
    }

    private void registerReplacementSynchronization(FileStorageService.StagedReplacement staged, long fileId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    storage.finishStagedReplacement(staged);
                } catch (RuntimeException exception) {
                    LOGGER.error("File {} content was replaced but backup cleanup failed at {}.",
                            fileId, staged.backup(), exception);
                }
            }

            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        storage.restoreStagedReplacement(staged);
                    } catch (RuntimeException exception) {
                        LOGGER.error("Could not restore prior content for file {} after rollback.", fileId, exception);
                    }
                }
            }
        });
    }

    public record DownloadFile(Path path, String originalName) {
    }
}
