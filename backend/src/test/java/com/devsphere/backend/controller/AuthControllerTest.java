package com.devsphere.backend.controller;

import com.devsphere.backend.dto.ApiDtos.LoginRequest;
import com.devsphere.backend.dto.ApiDtos.UserResponse;
import com.devsphere.backend.security.UserPrincipal;
import com.devsphere.backend.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthControllerTest {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginPersistsAuthenticatedContextInSessionRepository() {
        AuthService auth = mock(AuthService.class);
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        SecurityContextRepository contexts = mock(SecurityContextRepository.class);
        AuthController controller = new AuthController(auth, authenticationManager, contexts);
        UserPrincipal principal = new UserPrincipal(11, "Dev User", "dev_user", "dev@example.com",
                "not-returned", "Java");
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(principal,
                null, principal.getAuthorities());
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(auth.currentUser(principal)).thenReturn(new UserResponse(11, "Dev User", "dev_user",
                "dev@example.com", "Java"));

        UserResponse response = controller.login(new LoginRequest(" dev_user ", "SomePass123!"),
                new MockHttpServletRequest(), new MockHttpServletResponse());

        assertEquals("dev_user", response.username());
        verify(contexts).saveContext(any(), any(), any(HttpServletResponse.class));
    }
}
