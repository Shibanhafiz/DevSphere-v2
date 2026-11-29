package com.devsphere.backend.controller;

import com.devsphere.backend.dto.ApiDtos.AddMemberRequest;
import com.devsphere.backend.dto.ApiDtos.MemberResponse;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.dto.ApiDtos.ProjectRequest;
import com.devsphere.backend.dto.ApiDtos.ProjectResponse;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.service.ProjectService;
import com.devsphere.backend.util.PageRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {
    private final ProjectService projects;

    public ProjectController(ProjectService projects) {
        this.projects = projects;
    }

    @GetMapping
    public PageResponse<ProjectResponse> list(@AuthenticationPrincipal UserPrincipal principal,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return projects.list(principal.id(), PageRequest.of(page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(@AuthenticationPrincipal UserPrincipal principal,
                                  @Valid @RequestBody ProjectRequest request) {
        return projects.create(request, principal.id());
    }

    @GetMapping("/{projectId}")
    public ProjectResponse get(@PathVariable long projectId, @AuthenticationPrincipal UserPrincipal principal) {
        return projects.get(projectId, principal.id());
    }

    @PutMapping("/{projectId}")
    public ProjectResponse update(@PathVariable long projectId, @AuthenticationPrincipal UserPrincipal principal,
                                  @Valid @RequestBody ProjectRequest request) {
        return projects.update(projectId, request, principal.id());
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long projectId, @AuthenticationPrincipal UserPrincipal principal) {
        projects.delete(projectId, principal.id());
    }

    @GetMapping("/{projectId}/members")
    public List<MemberResponse> members(@PathVariable long projectId,
                                        @AuthenticationPrincipal UserPrincipal principal) {
        return projects.members(projectId, principal.id());
    }

    @PostMapping("/{projectId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse addMember(@PathVariable long projectId, @AuthenticationPrincipal UserPrincipal principal,
                                    @Valid @RequestBody AddMemberRequest request) {
        return projects.addMember(projectId, request, principal.id());
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable long projectId, @PathVariable long userId,
                             @AuthenticationPrincipal UserPrincipal principal) {
        projects.removeMember(projectId, userId, principal.id());
    }
}
