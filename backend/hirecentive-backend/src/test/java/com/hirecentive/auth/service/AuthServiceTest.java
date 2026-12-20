package com.hirecentive.auth.service;

import com.hirecentive.user.dto.response.UserResponse;
import com.hirecentive.user.entity.Role;
import com.hirecentive.user.entity.User;
import com.hirecentive.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    void shouldReturnUserResponseWhenUserExists() {
        // Arrange
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(user.getFullName()).thenReturn("Rahul Sharma");
        when(user.getEmail()).thenReturn("student@giet.edu");
        when(user.getRole()).thenReturn(Role.STUDENT);

        when(userRepository.findByEmail("student@giet.edu"))
                .thenReturn(Optional.of(user));

        // Act
        UserResponse response = authService.getCurrentUser("student@giet.edu");

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Rahul Sharma", response.getFullName());
        assertEquals("student@giet.edu", response.getEmail());
        assertEquals(Role.STUDENT, response.getRole());

        verify(userRepository).findByEmail("student@giet.edu");
    }

    @Test
    void shouldThrowExceptionWhenUserNotFound() {
        // Arrange
        when(userRepository.findByEmail("missing@giet.edu"))
                .thenReturn(Optional.empty());

        // Act & Assert
        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> authService.getCurrentUser("missing@giet.edu")
        );

        assertEquals(
                "User not found with email: missing@giet.edu",
                exception.getMessage()
        );

        verify(userRepository).findByEmail("missing@giet.edu");
    }
}
