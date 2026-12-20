package com.hirecentive.user.service;

import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import com.hirecentive.organization.policy.OrganizationAccessPolicy;
import com.hirecentive.user.entity.Role;
import com.hirecentive.user.entity.User;
import com.hirecentive.user.entity.UserStatus;
import com.hirecentive.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrganizationAccessPolicy organizationAccessPolicy;

    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void shouldLoadActiveUserSuccessfully() {

        // Arrange
        User user = mock(User.class);

        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(user));

        when(user.getOrganization()).thenReturn(null);
        when(user.getEmail()).thenReturn("student@example.com");
        when(user.getPasswordHash()).thenReturn("$2a$12$hashedPassword");
        when(user.getRole()).thenReturn(Role.STUDENT);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        // Act
        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername("student@example.com");

        // Assert
        assertNotNull(userDetails);
        assertEquals("student@example.com", userDetails.getUsername());
        assertEquals("$2a$12$hashedPassword", userDetails.getPassword());
        assertTrue(userDetails.isEnabled());
        assertTrue(userDetails.isAccountNonLocked());
        assertTrue(userDetails.getAuthorities()
                .stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_STUDENT")));

        verifyNoInteractions(organizationAccessPolicy);
    }

    @Test
    void shouldReturnDisabledUserWhenStatusIsInactive() {

        // Arrange
        User user = mock(User.class);

        when(userRepository.findByEmail("inactive@example.com"))
                .thenReturn(Optional.of(user));

        when(user.getOrganization()).thenReturn(null);
        when(user.getEmail()).thenReturn("inactive@example.com");
        when(user.getPasswordHash()).thenReturn("$2a$12$hashedPassword");
        when(user.getRole()).thenReturn(Role.STUDENT);
        when(user.getStatus()).thenReturn(UserStatus.INACTIVE);

        // Act
        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername("inactive@example.com");

        // Assert
        assertNotNull(userDetails);
        assertFalse(userDetails.isEnabled());
        assertTrue(userDetails.isAccountNonLocked());

        verifyNoInteractions(organizationAccessPolicy);
    }

    @Test
    void shouldReturnLockedUserWhenStatusIsLocked() {

        // Arrange
        User user = mock(User.class);

        when(userRepository.findByEmail("locked@example.com"))
                .thenReturn(Optional.of(user));

        when(user.getOrganization()).thenReturn(null);
        when(user.getEmail()).thenReturn("locked@example.com");
        when(user.getPasswordHash()).thenReturn("$2a$12$hashedPassword");
        when(user.getRole()).thenReturn(Role.STUDENT);
        when(user.getStatus()).thenReturn(UserStatus.LOCKED);

        // Act
        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername("locked@example.com");

        // Assert
        assertNotNull(userDetails);
        assertTrue(userDetails.isEnabled());
        assertFalse(userDetails.isAccountNonLocked());

        verifyNoInteractions(organizationAccessPolicy);
    }

    @Test
    void shouldAllowSuperAdminWithoutOrganization() {

        // Arrange
        User user = mock(User.class);

        when(userRepository.findByEmail("admin@hirecentive.com"))
                .thenReturn(Optional.of(user));

        when(user.getOrganization()).thenReturn(null);
        when(user.getEmail()).thenReturn("admin@hirecentive.com");
        when(user.getPasswordHash()).thenReturn("$2a$12$hashedPassword");
        when(user.getRole()).thenReturn(Role.SUPER_ADMIN);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        // Act
        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername("admin@hirecentive.com");

        // Assert
        assertNotNull(userDetails);
        assertEquals("admin@hirecentive.com", userDetails.getUsername());
        assertEquals("$2a$12$hashedPassword", userDetails.getPassword());
        assertTrue(userDetails.isEnabled());
        assertTrue(userDetails.isAccountNonLocked());
        assertTrue(userDetails.getAuthorities()
                .stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_SUPER_ADMIN")));

        verifyNoInteractions(organizationAccessPolicy);
    }

    @Test
    void shouldRejectLoginWhenOrganizationIsSuspended() {

        // Arrange
        User user = mock(User.class);
        Organization organization = mock(Organization.class);

        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(user));

        when(user.getOrganization()).thenReturn(organization);
        when(organization.getStatus()).thenReturn(OrganizationStatus.SUSPENDED);

        doThrow(new OrganizationAccessDeniedException(
                "Organization is not allowed to log in."
        ))
                .when(organizationAccessPolicy)
                .validateLoginAccess(OrganizationStatus.SUSPENDED);

        // Act & Assert
        OrganizationAccessDeniedException exception = assertThrows(
                OrganizationAccessDeniedException.class,
                () -> customUserDetailsService.loadUserByUsername("student@example.com")
        );

        assertEquals(
                "Organization is not allowed to log in.",
                exception.getMessage()
        );

        verify(userRepository)
                .findByEmail("student@example.com");

        verify(organizationAccessPolicy)
                .validateLoginAccess(OrganizationStatus.SUSPENDED);
    }

    @Test
    void shouldThrowExceptionWhenUserNotFound() {

        // Arrange
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        // Act & Assert
        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> customUserDetailsService.loadUserByUsername("missing@example.com")
        );

        assertEquals(
                "User not found with email: missing@example.com",
                exception.getMessage()
        );

        verify(userRepository)
                .findByEmail("missing@example.com");

        verifyNoInteractions(organizationAccessPolicy);
    }

    @Test
    void shouldNormalizeEmailBeforeLookingUpUser() {

        String inputEmail = "  STUDENT@GIET.EDU  ";
        String normalizedEmail = "student@giet.edu";

        User user = mock(User.class);

        when(user.getEmail()).thenReturn(normalizedEmail);
        when(user.getPasswordHash()).thenReturn("encodedPassword");
        when(user.getRole()).thenReturn(Role.STUDENT);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.getOrganization()).thenReturn(null);

        when(userRepository.findByEmail(normalizedEmail))
                .thenReturn(Optional.of(user));

        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername(inputEmail);

        assertEquals(normalizedEmail, userDetails.getUsername());

        verify(userRepository).findByEmail(normalizedEmail);
    }
}
