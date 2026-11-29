package com.devsphere.backend.controller;

import com.devsphere.backend.dto.ApiDtos.ProjectAnalyticsResponse;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.service.ContributionService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics/projects")
public class AnalyticsController {
    private final ContributionService contributions;

    public AnalyticsController(ContributionService contributions) {
        this.contributions = contributions;
    }

    @GetMapping("/{projectId}")
    public ProjectAnalyticsResponse project(@PathVariable long projectId,
                                            @AuthenticationPrincipal UserPrincipal principal) {
        return contributions.analytics(projectId, principal.id());
    }
}
