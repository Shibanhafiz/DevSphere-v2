package com.devsphere.backend.controller;

import com.devsphere.backend.dto.ApiDtos.CommentRequest;
import com.devsphere.backend.dto.ApiDtos.CommentResponse;
import com.devsphere.backend.dto.ApiDtos.IssueActivityResponse;
import com.devsphere.backend.dto.ApiDtos.IssueRequest;
import com.devsphere.backend.dto.ApiDtos.IssuePatchRequest;
import com.devsphere.backend.dto.ApiDtos.IssueResponse;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.service.IssueService;
import com.devsphere.backend.util.PageRequest;
import com.devsphere.backend.domain.IssuePriority;
import com.devsphere.backend.domain.IssueStatus;
import com.devsphere.backend.domain.IssueType;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class IssueController {
    private final IssueService issues;

    public IssueController(IssueService issues) {
        this.issues = issues;
    }

    @GetMapping("/issues")
    public PageResponse<IssueResponse> list(@AuthenticationPrincipal UserPrincipal principal,
                                            @RequestParam(required = false) String search,
                                            @RequestParam(required = false) IssueStatus status,
                                            @RequestParam(required = false) IssuePriority priority,
                                            @RequestParam(required = false) IssueType type,
                                            @RequestParam(required = false) Long assigneeId,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return issues.list(principal.id(), search, status, priority, type, assigneeId, PageRequest.of(page, size));
    }

    @PostMapping("/projects/{projectId}/issues")
    @ResponseStatus(HttpStatus.CREATED)
    public IssueResponse create(@PathVariable long projectId, @AuthenticationPrincipal UserPrincipal principal,
                                @Valid @RequestBody IssueRequest request) {
        return issues.create(projectId, request, principal.id());
    }

    @GetMapping("/projects/{projectId}/issues")
    public PageResponse<IssueResponse> listProject(@PathVariable long projectId,
                                                   @AuthenticationPrincipal UserPrincipal principal,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return issues.listProject(projectId, principal.id(), PageRequest.of(page, size));
    }

    @GetMapping("/issues/{issueId}")
    public IssueResponse get(@PathVariable long issueId, @AuthenticationPrincipal UserPrincipal principal) {
        return issues.get(issueId, principal.id());
    }

    @PatchMapping("/issues/{issueId}")
    public IssueResponse update(@PathVariable long issueId, @AuthenticationPrincipal UserPrincipal principal,
                                @Valid @RequestBody IssuePatchRequest request) {
        return issues.update(issueId, request, principal.id());
    }

    @GetMapping("/issues/{issueId}/comments")
    public List<CommentResponse> comments(@PathVariable long issueId,
                                          @AuthenticationPrincipal UserPrincipal principal) {
        return issues.comments(issueId, principal.id());
    }

    @PostMapping("/issues/{issueId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable long issueId,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      @Valid @RequestBody CommentRequest request) {
        return issues.addComment(issueId, request, principal.id());
    }

    @GetMapping("/issues/{issueId}/activity")
    public List<IssueActivityResponse> activities(@PathVariable long issueId,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        return issues.activities(issueId, principal.id());
    }
}
