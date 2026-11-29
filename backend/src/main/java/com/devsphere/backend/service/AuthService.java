package com.devsphere.backend.service;

import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.dto.ApiDtos.RegisterRequest;
import com.devsphere.backend.dto.ApiDtos.UserResponse;
import com.devsphere.backend.exception.ApiException;
import com.devsphere.backend.repository.UserRepository;
import com.devsphere.backend.security.UserPrincipal;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{3,30}$");

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final DatabaseAccessGuard databaseGuard;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, DatabaseAccessGuard databaseGuard) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.databaseGuard = databaseGuard;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        databaseGuard.requireConfigured();
        if (!USERNAME_PATTERN.matcher(request.username()).matches()) {
            throw new IllegalArgumentException("Username must contain 3–30 letters, numbers, or underscores.");
        }
        if (!request.password().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must be no more than 72 UTF-8 bytes for BCrypt.");
        }
        String email = request.email().trim().toLowerCase();
        String username = request.username().trim();
        if (users.existsByUsernameOrEmail(username, email)) {
            throw ApiException.conflict("That username or email is already registered.");
        }
        try {
            var user = users.create(request.fullName().trim(), username, email,
                    passwordEncoder.encode(request.password()), request.skills());
            return new UserResponse(user.id(), user.fullName(), user.username(), user.email(), user.skills());
        } catch (DuplicateKeyException exception) {
            throw ApiException.conflict("That username or email is already registered.");
        }
    }

    public UserResponse currentUser(UserPrincipal principal) {
        databaseGuard.requireConfigured();
        return new UserResponse(principal.id(), principal.fullName(), principal.username(),
                principal.email(), principal.skills());
    }
}
