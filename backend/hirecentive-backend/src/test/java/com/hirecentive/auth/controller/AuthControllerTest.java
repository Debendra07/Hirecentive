package com.hirecentive.auth.controller;

import com.hirecentive.auth.service.AuthService;
import com.hirecentive.user.dto.response.UserResponse;
import com.hirecentive.user.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    @WithMockUser(username = "student@giet.edu", roles = "STUDENT")
    void shouldReturnCurrentUserProfileWhenAuthenticated() throws Exception {
        // Arrange
        UserResponse userResponse = new UserResponse(
                1L,
                "Rahul Sharma",
                "student@giet.edu",
                Role.STUDENT
        );

        when(authService.getCurrentUser("student@giet.edu"))
                .thenReturn(userResponse);

        // Act & Assert
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.fullName").value("Rahul Sharma"))
                .andExpect(jsonPath("$.email").value("student@giet.edu"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        verify(authService).getCurrentUser("student@giet.edu");
    }

    @Test
    void shouldRejectUnauthenticatedRequestToMeEndpoint() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(authService);
    }

    @Test
    void shouldRejectAnonymousAuthentication() throws Exception {

        mockMvc.perform(get("/api/v1/auth/me")
                        .with(anonymous()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(authService);
    }
}
