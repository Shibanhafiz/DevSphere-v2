package com.devsphere.backend.controller;

import com.devsphere.backend.dto.ApiDtos.ProfileResponse;
import com.devsphere.backend.dto.ApiDtos.ProfileUpdateRequest;
import com.devsphere.backend.dto.ApiDtos.PublicProfileResponse;
import com.devsphere.backend.dto.ApiDtos.SkillsRequest;
import com.devsphere.backend.dto.ApiDtos.SkillsResponse;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {
    private final ProfileService profiles;

    public ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/me")
    public ProfileResponse ownProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return profiles.getOwnProfile(principal.id());
    }

    @PutMapping("/me")
    public ProfileResponse update(@AuthenticationPrincipal UserPrincipal principal,
                                  @Valid @RequestBody ProfileUpdateRequest request) {
        return profiles.update(principal.id(), request);
    }

    @GetMapping("/me/skills")
    public SkillsResponse skills(@AuthenticationPrincipal UserPrincipal principal) {
        return new SkillsResponse(profiles.getSkills(principal.id()));
    }

    @PutMapping("/me/skills")
    public ProfileResponse updateSkills(@AuthenticationPrincipal UserPrincipal principal,
                                        @Valid @RequestBody SkillsRequest request) {
        return profiles.updateSkills(principal.id(), request);
    }

    @GetMapping("/{username}")
    public PublicProfileResponse publicProfile(@PathVariable String username) {
        return profiles.getPublicProfile(username);
    }
}
