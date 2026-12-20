package com.hirecentive.organization.service;

import com.hirecentive.organization.dto.response.OrganizationResponse;
import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import com.hirecentive.organization.repository.OrganizationRepository;
import com.hirecentive.user.entity.Role;
import com.hirecentive.user.entity.User;
import com.hirecentive.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class OrganizationServiceReadSecurityTest {

    @Autowired
    private OrganizationService organizationService;

    @MockitoBean
    private OrganizationRepository organizationRepository;

    @MockitoBean
    private UserRepository userRepository;

    // 1. SUPER_ADMIN reads an ACTIVE organization -> Allowed
    @Test
    @WithMockUser(username = "admin@hirecentive.com", roles = "SUPER_ADMIN")
    void shouldAllowSuperAdminToReadActiveOrganization() {
        // Arrange
        Long organizationId = 1L;

        Organization targetOrganization = mock(Organization.class);
        when(targetOrganization.getId()).thenReturn(organizationId);
        when(targetOrganization.getName()).thenReturn("GIET University");
        when(targetOrganization.getCode()).thenReturn("GIET");
        when(targetOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        User superAdmin = mock(User.class);
        when(superAdmin.getRole()).thenReturn(Role.SUPER_ADMIN);
        when(superAdmin.getOrganization()).thenReturn(null);

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(targetOrganization));
        when(userRepository.findByEmail("admin@hirecentive.com"))
                .thenReturn(Optional.of(superAdmin));

        // Act
        OrganizationResponse response =
                organizationService.getOrganizationById(organizationId);

        // Assert
        assertNotNull(response);
        assertEquals(organizationId, response.getId());
        assertEquals("GIET", response.getCode());
    }

    // 2. STUDENT reads their own ACTIVE organization -> Allowed
    @Test
    @WithMockUser(username = "student@giet.edu", roles = "STUDENT")
    void shouldAllowStudentToReadOwnActiveOrganization() {
        // Arrange
        Long organizationId = 1L;

        Organization ownOrganization = mock(Organization.class);
        when(ownOrganization.getId()).thenReturn(organizationId);
        when(ownOrganization.getName()).thenReturn("GIET University");
        when(ownOrganization.getCode()).thenReturn("GIET");
        when(ownOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        User student = mock(User.class);
        when(student.getRole()).thenReturn(Role.STUDENT);
        when(student.getOrganization()).thenReturn(ownOrganization);

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(ownOrganization));
        when(userRepository.findByEmail("student@giet.edu"))
                .thenReturn(Optional.of(student));

        // Act
        OrganizationResponse response =
                organizationService.getOrganizationById(organizationId);

        // Assert
        assertNotNull(response);
        assertEquals(organizationId, response.getId());
        assertEquals("GIET", response.getCode());
    }

    // 3. STUDENT reads another organization's records -> Denied
    @Test
    @WithMockUser(username = "student@giet.edu", roles = "STUDENT")
    void shouldDenyStudentFromReadingAnotherOrganization() {
        // Arrange
        Long ownOrganizationId = 1L;
        Long otherOrganizationId = 2L;

        Organization ownOrganization = mock(Organization.class);
        when(ownOrganization.getId()).thenReturn(ownOrganizationId);

        Organization otherOrganization = mock(Organization.class);
        when(otherOrganization.getId()).thenReturn(otherOrganizationId);
        when(otherOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        User student = mock(User.class);
        when(student.getRole()).thenReturn(Role.STUDENT);
        when(student.getOrganization()).thenReturn(ownOrganization);

        when(organizationRepository.findById(otherOrganizationId))
                .thenReturn(Optional.of(otherOrganization));
        when(userRepository.findByEmail("student@giet.edu"))
                .thenReturn(Optional.of(student));

        // Act & Assert
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.getOrganizationById(otherOrganizationId)
        );
    }

    // 4. Unauthenticated user reads organization -> Denied
    @Test
    void shouldDenyUnauthenticatedUserFromReadingOrganization() {
        // Arrange
        Long organizationId = 1L;

        // Act & Assert
        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> organizationService.getOrganizationById(organizationId)
        );

        verifyNoInteractions(organizationRepository);
        verifyNoInteractions(userRepository);
    }

    // 5. SUPER_ADMIN cannot read a SUSPENDED organization -> Denied
    @Test
    @WithMockUser(username = "admin@hirecentive.com", roles = "SUPER_ADMIN")
    void shouldDenySuperAdminFromReadingSuspendedOrganization() {
        // Arrange
        Long organizationId = 1L;

        Organization suspendedOrganization = mock(Organization.class);
        when(suspendedOrganization.getStatus()).thenReturn(OrganizationStatus.SUSPENDED);

        User superAdmin = mock(User.class);

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(suspendedOrganization));
        when(userRepository.findByEmail("admin@hirecentive.com"))
                .thenReturn(Optional.of(superAdmin));

        // Act & Assert
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.getOrganizationById(organizationId)
        );
    }

    // 6. Anonymous token user reads organization -> Denied
    @Test
    void shouldDenyAnonymousUserFromReadingOrganization() {
        // Arrange
        AnonymousAuthenticationToken anonymousToken =
                new AnonymousAuthenticationToken(
                        "anonymous-key",
                        "anonymousUser",
                        AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")
                );

        SecurityContextHolder.getContext().setAuthentication(anonymousToken);

        // Act & Assert
        try {
            assertThrows(
                    AccessDeniedException.class,
                    () -> organizationService.getOrganizationById(1L)
            );
        } finally {
            SecurityContextHolder.clearContext();
        }

        verifyNoInteractions(organizationRepository);
        verifyNoInteractions(userRepository);
    }
}
