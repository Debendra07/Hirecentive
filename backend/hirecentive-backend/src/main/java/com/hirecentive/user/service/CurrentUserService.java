package com.hirecentive.user.service;

import com.hirecentive.user.entity.User;
import com.hirecentive.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public User getCurrentUser() {

        // Step 1: Retrieve authentication information.
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // Step 2: Check whether the user is authenticated.
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new AuthenticationCredentialsNotFoundException(
                    "User is not authenticated."
            );
        }

        // Step 3: Retrieve the authenticated user's email.
        String email = authentication.getName();

        // Step 4: Find the actual database user.
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Authenticated user was not found."
                ));
    }
}