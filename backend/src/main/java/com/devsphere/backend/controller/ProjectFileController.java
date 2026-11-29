package com.devsphere.backend.controller;

import com.devsphere.backend.dto.ApiDtos.FileMetadataRequest;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.dto.ApiDtos.ProjectFileResponse;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.service.ProjectFileService;
import com.devsphere.backend.util.PageRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

@RestController
@RequestMapping("/api/projects/{projectId}/files")
public class ProjectFileController {
    private final ProjectFileService files;

    public ProjectFileController(ProjectFileService files) {
        this.files = files;
    }

    @GetMapping
    public PageResponse<ProjectFileResponse> list(@PathVariable long projectId,
                                                  @AuthenticationPrincipal UserPrincipal principal,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return files.list(projectId, principal.id(), PageRequest.of(page, size));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectFileResponse upload(@PathVariable long projectId,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      @RequestParam("file") MultipartFile upload,
                                      @RequestParam(required = false) String description) {
        return files.upload(projectId, upload, description, principal.id());
    }

    @GetMapping("/{fileId}")
    public ProjectFileResponse get(@PathVariable long projectId, @PathVariable long fileId,
                                   @AuthenticationPrincipal UserPrincipal principal) {
        return files.get(projectId, fileId, principal.id());
    }

    @GetMapping("/{fileId}/content")
    public ResponseEntity<InputStreamResource> download(@PathVariable long projectId, @PathVariable long fileId,
                                                        @AuthenticationPrincipal UserPrincipal principal) throws IOException {
        ProjectFileService.DownloadFile file = files.download(projectId, fileId, principal.id());
        long length = Files.size(file.path());
        InputStreamResource resource = new InputStreamResource(Files.newInputStream(file.path()));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(length)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.originalName(), StandardCharsets.UTF_8).build().toString())
                .body(resource);
    }

    @PutMapping("/{fileId}")
    public ProjectFileResponse updateMetadata(@PathVariable long projectId, @PathVariable long fileId,
                                              @AuthenticationPrincipal UserPrincipal principal,
                                              @Valid @RequestBody FileMetadataRequest request) {
        return files.updateMetadata(projectId, fileId, request, principal.id());
    }

    @PutMapping(path = "/{fileId}/content", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProjectFileResponse replaceContent(@PathVariable long projectId, @PathVariable long fileId,
                                              @AuthenticationPrincipal UserPrincipal principal,
                                              @RequestParam("file") MultipartFile upload) {
        return files.replaceContent(projectId, fileId, upload, principal.id());
    }

    @DeleteMapping("/{fileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long projectId, @PathVariable long fileId,
                       @AuthenticationPrincipal UserPrincipal principal) {
        files.delete(projectId, fileId, principal.id());
    }
}
