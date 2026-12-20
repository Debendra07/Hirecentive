package com.hirecentive.auth.controller;

import com.hirecentive.auth.service.AuthService;
import com.hirecentive.user.dto.response.UserResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser() {
        // 1. Retrieve the authentication object
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // 2–4. Check for null, unauthenticated, or anonymous token
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Authenticated user is required."
            );
        }

        // 5. Retrieve the email
        String email = authentication.getName();

        // 6. Call authService and return response
        UserResponse response = authService.getCurrentUser(email);
        return ResponseEntity.ok(response);
    }
}
