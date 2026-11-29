package com.devsphere.backend.service;

import com.devsphere.backend.config.FileProperties;
import com.devsphere.backend.config.StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileStorageServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void uploadUsesGeneratedPathAndStripsClientPathComponents() throws Exception {
        FileStorageService storage = new FileStorageService(new StorageProperties(temporaryDirectory),
                new FileProperties(1));
        MockMultipartFile upload = new MockMultipartFile("file", "../../escape.txt",
                "text/plain", "safe content".getBytes());

        FileStorageService.StoredFile saved = storage.store(23, upload);

        assertEquals("escape.txt", saved.originalName());
        Path storedPath = temporaryDirectory.resolve(saved.relativePath()).normalize();
        assertTrue(storedPath.startsWith(temporaryDirectory));
        assertTrue(Files.isRegularFile(storedPath));
        assertFalse(saved.storedName().contains("escape"));
    }

    @Test
    void rejectsPathsOutsideStorageRoot() {
        FileStorageService storage = new FileStorageService(new StorageProperties(temporaryDirectory),
                new FileProperties(1));

        assertThrows(FileStorageService.StorageException.class, () -> storage.existing("../outside.txt"));
    }
}
