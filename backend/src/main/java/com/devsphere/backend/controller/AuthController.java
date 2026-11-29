package com.devsphere.backend.controller;

import com.devsphere.backend.dto.ApiDtos.LoginRequest;
import com.devsphere.backend.dto.ApiDtos.RegisterRequest;
import com.devsphere.backend.dto.ApiDtos.UserResponse;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(AuthService auth, AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository) {
        this.auth = auth;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse user = auth.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/profiles/{username}").buildAndExpand(user.username()).toUri();
        return ResponseEntity.created(location).body(user);
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest,
                              HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        request.usernameOrEmail().trim(), request.password()));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        if (servletRequest.getSession(false) != null) servletRequest.changeSessionId();
        securityContextRepository.saveContext(context, servletRequest, response);
        return auth.currentUser((UserPrincipal) authentication.getPrincipal());
    }

    @GetMapping("/me")
    public UserResponse currentUser(@org.springframework.security.core.annotation.AuthenticationPrincipal UserPrincipal principal) {
        return auth.currentUser(principal);
    }
}
