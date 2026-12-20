
package com.hirecentive.config;

import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import com.hirecentive.user.entity.Role;
import com.hirecentive.user.entity.User;
import com.hirecentive.user.entity.UserStatus;
import com.hirecentive.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class AuthenticationProviderTest {

    @Autowired
    private AuthenticationProvider authenticationProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    // 1. ACTIVE user with correct password -> Authentication succeeds
    @Test
    void shouldAuthenticateActiveUserWithValidPassword() {

        // Arrange
        String email = "student@giet.edu";
        String rawPassword = "Password123!";

        User activeUser = mock(User.class);

        when(activeUser.getEmail()).thenReturn(email);
        when(activeUser.getPasswordHash())
                .thenReturn(passwordEncoder.encode(rawPassword));
        when(activeUser.getRole()).thenReturn(Role.STUDENT);
        when(activeUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(activeUser.getOrganization()).thenReturn(null);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(activeUser));

        UsernamePasswordAuthenticationToken authRequest =
                new UsernamePasswordAuthenticationToken(email, rawPassword);

        // Act
        Authentication authenticated =
                authenticationProvider.authenticate(authRequest);

        // Assert
        assertNotNull(authenticated);
        assertTrue(authenticated.isAuthenticated());
        assertEquals(email, authenticated.getName());

        assertTrue(authenticated.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_STUDENT")));
    }

    // 2. Incorrect password -> BadCredentialsException
    @Test
    void shouldRejectAuthenticationWithInvalidPassword() {

        // Arrange
        String email = "student@giet.edu";

        User activeUser = mock(User.class);

        when(activeUser.getEmail()).thenReturn(email);
        when(activeUser.getPasswordHash())
                .thenReturn(passwordEncoder.encode("CorrectPassword123!"));
        when(activeUser.getRole()).thenReturn(Role.STUDENT);
        when(activeUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(activeUser.getOrganization()).thenReturn(null);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(activeUser));

        UsernamePasswordAuthenticationToken authRequest =
                new UsernamePasswordAuthenticationToken(
                        email, "WrongPassword!");

        // Act & Assert
        assertThrows(
                BadCredentialsException.class,
                () -> authenticationProvider.authenticate(authRequest)
        );
    }

    // 3. INACTIVE user -> DisabledException
    @Test
    void shouldRejectInactiveUserWithDisabledException() {

        // Arrange
        String email = "inactive@giet.edu";
        String rawPassword = "Password123!";

        User inactiveUser = mock(User.class);

        when(inactiveUser.getEmail()).thenReturn(email);
        when(inactiveUser.getPasswordHash())
                .thenReturn(passwordEncoder.encode(rawPassword));
        when(inactiveUser.getRole()).thenReturn(Role.STUDENT);
        when(inactiveUser.getStatus()).thenReturn(UserStatus.INACTIVE);
        when(inactiveUser.getOrganization()).thenReturn(null);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(inactiveUser));

        UsernamePasswordAuthenticationToken authRequest =
                new UsernamePasswordAuthenticationToken(email, rawPassword);

        // Act & Assert
        assertThrows(
                DisabledException.class,
                () -> authenticationProvider.authenticate(authRequest)
        );
    }

    // 4. LOCKED user -> LockedException
    @Test
    void shouldRejectLockedUserWithLockedException() {

        // Arrange
        String email = "locked@giet.edu";
        String rawPassword = "Password123!";

        User lockedUser = mock(User.class);

        when(lockedUser.getEmail()).thenReturn(email);
        when(lockedUser.getPasswordHash())
                .thenReturn(passwordEncoder.encode(rawPassword));
        when(lockedUser.getRole()).thenReturn(Role.STUDENT);
        when(lockedUser.getStatus()).thenReturn(UserStatus.LOCKED);
        when(lockedUser.getOrganization()).thenReturn(null);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(lockedUser));

        UsernamePasswordAuthenticationToken authRequest =
                new UsernamePasswordAuthenticationToken(email, rawPassword);

        // Act & Assert
        assertThrows(
                LockedException.class,
                () -> authenticationProvider.authenticate(authRequest)
        );
    }

    // 5. Unknown email -> BadCredentialsException
    @Test
    void shouldRejectUnknownEmailWithBadCredentialsException() {

        // Arrange
        String email = "unknown@giet.edu";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        UsernamePasswordAuthenticationToken authRequest =
                new UsernamePasswordAuthenticationToken(
                        email, "Password123!");

        // Act & Assert
        assertThrows(
                BadCredentialsException.class,
                () -> authenticationProvider.authenticate(authRequest)
        );
    }

    // 6. User belonging to SUSPENDED organization -> Access denied
    @Test
    void shouldRejectUserFromSuspendedOrganization() {

        // Arrange
        String email = "student@giet.edu";
        String rawPassword = "Password123!";

        Organization suspendedOrganization = mock(Organization.class);

        when(suspendedOrganization.getStatus())
                .thenReturn(OrganizationStatus.SUSPENDED);

        User student = mock(User.class);

        when(student.getEmail()).thenReturn(email);
        when(student.getPasswordHash())
                .thenReturn(passwordEncoder.encode(rawPassword));
        when(student.getRole()).thenReturn(Role.STUDENT);
        when(student.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(student.getOrganization()).thenReturn(suspendedOrganization);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(student));

        UsernamePasswordAuthenticationToken authRequest =
                new UsernamePasswordAuthenticationToken(email, rawPassword);

        // Act & Assert
        InternalAuthenticationServiceException exception = assertThrows(
                InternalAuthenticationServiceException.class,
                () -> authenticationProvider.authenticate(authRequest)
        );

        assertInstanceOf(
                OrganizationAccessDeniedException.class,
                exception.getCause()
        );

        verify(userRepository).findByEmail(email);
    }
}
