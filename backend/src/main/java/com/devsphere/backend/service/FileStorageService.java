package com.devsphere.backend.service;

import com.devsphere.backend.config.FileProperties;
import com.devsphere.backend.config.StorageProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.FileVisitResult;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "png", "jpg", "jpeg", "gif", "bmp", "txt", "md", "csv", "java", "xml",
            "json", "sql", "yml", "yaml", "properties", "doc", "docx", "xls", "xlsx", "ppt",
            "pptx", "zip"
    );

    private final Path root;
    private final long maximumBytes;

    public FileStorageService(StorageProperties storage, FileProperties properties) {
        try {
            Files.createDirectories(storage.root().toAbsolutePath().normalize());
            this.root = storage.root().toRealPath();
        } catch (IOException exception) {
            throw new IllegalStateException("File storage directory could not be initialized.", exception);
        }
        this.maximumBytes = Math.multiplyExact(properties.maxSizeMb(), 1024L * 1024L);
    }

    public StoredFile store(long projectId, MultipartFile upload) {
        String originalName = safeOriginalName(upload.getOriginalFilename());
        String extension = extensionOf(originalName);
        validateExtension(extension);
        if (upload.getSize() > maximumBytes) {
            throw new IllegalArgumentException("File exceeds the configured maximum size of " + maximumBytes / (1024 * 1024) + " MiB.");
        }
        String generated = UUID.randomUUID().toString() + (extension.isBlank() ? "" : "." + extension);
        Path target = resolve("projects/" + projectId + "/uploaded-files/" + generated);
        writeAtomically(target, upload);
        return new StoredFile(originalName, generated, relative(target), fileSize(target), extension);
    }

    public StagedReplacement stageReplacement(String relativePath, MultipartFile upload) {
        Path target = resolve(relativePath);
        existing(relativePath);
        String extension = extensionOf(safeOriginalName(upload.getOriginalFilename()));
        validateExtension(extension);
        if (upload.getSize() > maximumBytes) {
            throw new IllegalArgumentException("File exceeds the configured maximum size of " + maximumBytes / (1024 * 1024) + " MiB.");
        }
        Path parent = target.getParent();
        Path temporary = parent.resolve("." + UUID.randomUUID() + ".upload");
        Path backup = parent.resolve("." + UUID.randomUUID() + ".backup");
        try {
            long size = copyWithLimit(upload.getInputStream(), temporary);
            move(target, backup);
            try {
                move(temporary, target);
            } catch (IOException exception) {
                move(backup, target);
                throw exception;
            }
            return new StagedReplacement(target, backup, size);
        } catch (IOException exception) {
            throw new StorageException("File content could not be replaced.", exception);
        } finally {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException exception) {
                throw new StorageException("Temporary upload file could not be removed.", exception);
            }
        }
    }

    public Path existing(String relativePath) {
        Path target = resolve(relativePath);
        if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new StorageException("The stored file is unavailable.");
        }
        return target;
    }

    public String sanitizeName(String value) {
        return safeOriginalName(value);
    }

    public String validatedExtension(String value) {
        String extension = extensionOf(safeOriginalName(value));
        validateExtension(extension);
        return extension;
    }

    public void delete(String relativePath) {
        Path target = resolve(relativePath);
        try {
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            throw new StorageException("The stored file could not be deleted.", exception);
        }
    }

    public StagedFileDeletion stageFileDeletion(String relativePath) {
        Path target = existing(relativePath);
        Path staged = target.resolveSibling("." + UUID.randomUUID() + ".deleted");
        try {
            move(target, staged);
            return new StagedFileDeletion(target, staged);
        } catch (IOException exception) {
            throw new StorageException("Stored file could not be staged for deletion.", exception);
        }
    }

    public void finishStagedFileDeletion(StagedFileDeletion staged) {
        if (staged == null) return;
        try {
            Files.deleteIfExists(resolve(root.relativize(staged.staged()).toString()));
        } catch (IOException exception) {
            throw new StorageException("Staged file could not be removed from storage.", exception);
        }
    }

    public void restoreStagedFileDeletion(StagedFileDeletion staged) {
        if (staged == null || !Files.exists(staged.staged(), LinkOption.NOFOLLOW_LINKS)) return;
        try {
            move(staged.staged(), staged.original());
        } catch (IOException exception) {
            throw new StorageException("Staged file could not be restored after rollback.", exception);
        }
    }

    public void finishStagedReplacement(StagedReplacement staged) {
        if (staged == null) return;
        try {
            Files.deleteIfExists(resolve(root.relativize(staged.backup()).toString()));
        } catch (IOException exception) {
            throw new StorageException("Replaced file backup could not be removed.", exception);
        }
    }

    public void restoreStagedReplacement(StagedReplacement staged) {
        if (staged == null || !Files.exists(staged.backup(), LinkOption.NOFOLLOW_LINKS)) return;
        try {
            Files.deleteIfExists(staged.target());
            move(staged.backup(), staged.target());
        } catch (IOException exception) {
            throw new StorageException("Replaced file could not be restored after rollback.", exception);
        }
    }

    public StagedDirectory stageProjectDirectoryDeletion(long projectId) {
        Path directory = resolve("projects/" + projectId);
        if (!Files.exists(directory, LinkOption.NOFOLLOW_LINKS)) return null;
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(directory)) {
            throw new StorageException("Project storage path is not a safe directory.");
        }
        Path staged = root.resolve(".deleted-" + UUID.randomUUID());
        try {
            move(directory, staged);
            return new StagedDirectory(directory, staged);
        } catch (IOException exception) {
            throw new StorageException("Project files could not be staged for deletion.", exception);
        }
    }

    public void finishStagedDeletion(StagedDirectory staged) {
        if (staged == null) return;
        Path target = resolve(root.relativize(staged.staged()).toString());
        try {
            Files.walkFileTree(target, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                    if (Files.isSymbolicLink(file)) throw new StorageException("Project storage contains a symbolic link.");
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path directory, IOException exception) throws IOException {
                    if (exception != null) throw exception;
                    Files.delete(directory);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException exception) {
            throw new StorageException("Staged project files could not be removed from storage.", exception);
        }
    }

    public void restoreStagedDirectory(StagedDirectory staged) {
        if (staged == null || !Files.exists(staged.staged(), LinkOption.NOFOLLOW_LINKS)) return;
        if (Files.exists(staged.original(), LinkOption.NOFOLLOW_LINKS)) {
            throw new StorageException("Original project storage path already exists; staged files were not restored.");
        }
        try {
            createSafeDirectories(staged.original().getParent());
            move(staged.staged(), staged.original());
        } catch (IOException exception) {
            throw new StorageException("Staged project files could not be restored.", exception);
        }
    }

    private Path resolve(String relativePath) {
        Path relative;
        try {
            relative = Path.of(relativePath).normalize();
        } catch (RuntimeException exception) {
            throw new StorageException("Stored file path is invalid.", exception);
        }
        if (relative.isAbsolute() || relative.startsWith("..")) {
            throw new StorageException("Stored file path is outside the configured storage directory.");
        }
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            throw new StorageException("Stored file path is outside the configured storage directory.");
        }
        Path current = root;
        for (Path segment : root.relativize(target)) {
            current = current.resolve(segment);
            if (Files.isSymbolicLink(current)) {
                throw new StorageException("Stored file path traverses a symbolic link.");
            }
        }
        return target;
    }

    private void writeAtomically(Path target, MultipartFile upload) {
        Path parent = target.getParent();
        try {
            createSafeDirectories(parent);
            Path temporary = parent.resolve("." + UUID.randomUUID() + ".upload");
            try {
                long copied = copyWithLimit(upload.getInputStream(), temporary);
                if (copied > maximumBytes) {
                    throw new IllegalArgumentException("File exceeds the configured maximum size of " + maximumBytes / (1024 * 1024) + " MiB.");
                }
                move(temporary, target);
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException exception) {
            throw new StorageException("File could not be written to storage.", exception);
        }
    }

    private void createSafeDirectories(Path directory) throws IOException {
        Path current = root;
        for (Path segment : root.relativize(directory)) {
            current = current.resolve(segment);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
                if (Files.isSymbolicLink(current) || !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                    throw new StorageException("Storage path contains an unsafe directory.");
                }
            } else {
                Files.createDirectory(current);
            }
        }
    }

    private long copyWithLimit(InputStream input, Path target) throws IOException {
        long copied = 0;
        byte[] buffer = new byte[8192];
        try (InputStream source = input;
             var output = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            int count;
            while ((count = source.read(buffer)) != -1) {
                copied += count;
                if (copied > maximumBytes) {
                    throw new IllegalArgumentException("File exceeds the configured maximum size of " + maximumBytes / (1024 * 1024) + " MiB.");
                }
                output.write(buffer, 0, count);
            }
        }
        return copied;
    }

    private void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String safeOriginalName(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("A filename is required.");
        String name = value.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isBlank() || name.length() > 255 || name.equals(".") || name.equals("..")) {
            throw new IllegalArgumentException("Filename must be a non-empty basename of at most 255 characters.");
        }
        return name;
    }

    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) return "";
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private void validateExtension(String extension) {
        if (!extension.isBlank() && !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("This file type is not supported.");
        }
    }

    private String relative(Path target) {
        return root.relativize(target).toString().replace('\\', '/');
    }

    private long fileSize(Path path) {
        try {
            return Files.size(path);
        } catch (IOException exception) {
            throw new StorageException("Stored file size could not be determined.", exception);
        }
    }

    public record StoredFile(String originalName, String storedName, String relativePath, long size, String extension) {
    }

    public record StagedDirectory(Path original, Path staged) {
    }

    public record StagedFileDeletion(Path original, Path staged) {
    }

    public record StagedReplacement(Path target, Path backup, long size) {
    }

    public static class StorageException extends RuntimeException {
        public StorageException(String message) {
            super(message);
        }

        public StorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
