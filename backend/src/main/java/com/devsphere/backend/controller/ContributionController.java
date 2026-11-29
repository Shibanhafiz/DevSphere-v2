package com.devsphere.backend.controller;

import com.devsphere.backend.dto.ApiDtos.ContributionActivityResponse;
import com.devsphere.backend.dto.ApiDtos.ContributionDayResponse;
import com.devsphere.backend.dto.ApiDtos.ContributionSummaryResponse;
import com.devsphere.backend.dto.ApiDtos.LeaderboardResponse;
import com.devsphere.backend.dto.ApiDtos.PageResponse;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.service.ContributionService;
import com.devsphere.backend.util.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
public class ContributionController {
    private final ContributionService contributions;

    public ContributionController(ContributionService contributions) {
        this.contributions = contributions;
    }

    @GetMapping("/api/contributions/me")
    public ContributionSummaryResponse summary(@AuthenticationPrincipal UserPrincipal principal) {
        return contributions.summary(principal.id());
    }

    @GetMapping("/api/contributions/me/recent")
    public List<ContributionActivityResponse> recent(@AuthenticationPrincipal UserPrincipal principal) {
        return contributions.recent(principal.id());
    }

    @GetMapping("/api/contributions/me/heatmap")
    public List<ContributionDayResponse> heatmap(@AuthenticationPrincipal UserPrincipal principal,
                                                 @RequestParam(required = false) LocalDate from,
                                                 @RequestParam(required = false) LocalDate to) {
        LocalDate endExclusive = to == null ? LocalDate.now().plusDays(1) : to;
        LocalDate startInclusive = from == null ? endExclusive.minusDays(366) : from;
        return contributions.heatmap(principal.id(), startInclusive, endExclusive);
    }

    @GetMapping("/api/leaderboard")
    public PageResponse<LeaderboardResponse> leaderboard(@AuthenticationPrincipal UserPrincipal principal,
                                                          @RequestParam(required = false) Long projectId,
                                                          @RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "20") int size) {
        return contributions.leaderboard(projectId, principal.id(), PageRequest.of(page, size));
    }
}
