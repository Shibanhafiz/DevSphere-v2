package com.devsphere.backend.service;

import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.dto.ApiDtos.RegisterRequest;
import com.devsphere.backend.entity.UserRecord;
import com.devsphere.backend.repository.UserRepository;
import com.devsphere.backend.domain.ProfileVisibility;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    @Test
    void springEncoderVerifiesExistingJbcryptHashes() {
        String oldHash = BCrypt.hashpw("LegacyPass123!", BCrypt.gensalt(12));
        assertTrue(new BCryptPasswordEncoder(12).matches("LegacyPass123!", oldHash));
    }

    @Test
    void springEncoderVerifiesLegacyPasswordsLongerThanBcryptInputLimit() {
        String oldPassword = "a".repeat(80);
        String oldHash = BCrypt.hashpw(oldPassword, BCrypt.gensalt(12));

        assertTrue(new BCryptPasswordEncoder(12).matches(oldPassword, oldHash));
    }

    @Test
    void registrationStoresOnlyEncodedPassword() {
        UserRepository users = mock(UserRepository.class);
        DatabaseAccessGuard guard = mock(DatabaseAccessGuard.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
        AuthService service = new AuthService(users, encoder, guard);
        when(users.existsByUsernameOrEmail("dev_user", "dev@example.com")).thenReturn(false);
        when(users.create(eq("Dev User"), eq("dev_user"), eq("dev@example.com"), anyString(), eq("Java")))
                .thenAnswer(invocation -> new UserRecord(7, "Dev User", "dev_user", "dev@example.com",
                        invocation.getArgument(3), "Java", null, null, null, null, null,
                        ProfileVisibility.PRIVATE, LocalDateTime.now()));

        service.register(new RegisterRequest(" Dev User ", "dev_user", "DEV@example.com",
                "SomePass123!", "SomePass123!", "Java"));

        var savedHash = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(users).create(eq("Dev User"), eq("dev_user"), eq("dev@example.com"), savedHash.capture(), eq("Java"));
        assertNotEquals("SomePass123!", savedHash.getValue());
        assertTrue(encoder.matches("SomePass123!", savedHash.getValue()));
    }

    @Test
    void mismatchedPasswordsAreRejectedBeforeWriting() {
        UserRepository users = mock(UserRepository.class);
        AuthService service = new AuthService(users, new BCryptPasswordEncoder(4), mock(DatabaseAccessGuard.class));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () ->
                service.register(new RegisterRequest("Dev User", "dev_user", "dev@example.com",
                        "SomePass123!", "OtherPass123!", null)));

        verify(users, never()).create(anyString(), anyString(), anyString(), anyString(), anyString());
    }
}
