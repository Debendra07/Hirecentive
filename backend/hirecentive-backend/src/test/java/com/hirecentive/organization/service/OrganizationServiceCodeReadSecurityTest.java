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
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class OrganizationServiceCodeReadSecurityTest {

    @Autowired
    private OrganizationService organizationService;

    @MockitoBean
    private OrganizationRepository organizationRepository;

    @MockitoBean
    private UserRepository userRepository;

    // 1. SUPER_ADMIN reads an ACTIVE organization by code -> Allowed
    @Test
    @WithMockUser(username = "admin@hirecentive.com", roles = "SUPER_ADMIN")
    void shouldAllowSuperAdminToReadActiveOrganizationByCode() {
        // Arrange
        String organizationCode = "GIET";

        Organization targetOrganization = mock(Organization.class);
        when(targetOrganization.getId()).thenReturn(1L);
        when(targetOrganization.getName()).thenReturn("GIET University");
        when(targetOrganization.getCode()).thenReturn(organizationCode);
        when(targetOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        User superAdmin = mock(User.class);
        when(superAdmin.getRole()).thenReturn(Role.SUPER_ADMIN);
        when(superAdmin.getOrganization()).thenReturn(null);

        when(organizationRepository.findByCode(organizationCode))
                .thenReturn(Optional.of(targetOrganization));
        when(userRepository.findByEmail("admin@hirecentive.com"))
                .thenReturn(Optional.of(superAdmin));

        // Act
        OrganizationResponse response =
                organizationService.getOrganizationByCode(organizationCode);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(organizationCode, response.getCode());
    }

    // 2. STUDENT reads their own organization by code -> Allowed
    @Test
    @WithMockUser(username = "student@giet.edu", roles = "STUDENT")
    void shouldAllowStudentToReadOwnActiveOrganizationByCode() {
        // Arrange
        String organizationCode = "GIET";

        Organization ownOrganization = mock(Organization.class);
        when(ownOrganization.getId()).thenReturn(1L);
        when(ownOrganization.getName()).thenReturn("GIET University");
        when(ownOrganization.getCode()).thenReturn(organizationCode);
        when(ownOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        User student = mock(User.class);
        when(student.getRole()).thenReturn(Role.STUDENT);
        when(student.getOrganization()).thenReturn(ownOrganization);

        when(organizationRepository.findByCode(organizationCode))
                .thenReturn(Optional.of(ownOrganization));
        when(userRepository.findByEmail("student@giet.edu"))
                .thenReturn(Optional.of(student));

        // Act
        OrganizationResponse response =
                organizationService.getOrganizationByCode(organizationCode);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(organizationCode, response.getCode());
    }

    // 3. STUDENT reads another organization's code -> Denied
    @Test
    @WithMockUser(username = "student@giet.edu", roles = "STUDENT")
    void shouldDenyStudentFromReadingAnotherOrganizationByCode() {
        // Arrange
        String otherOrganizationCode = "RGIT";

        Organization ownOrganization = mock(Organization.class);
        when(ownOrganization.getId()).thenReturn(1L);

        Organization otherOrganization = mock(Organization.class);
        when(otherOrganization.getId()).thenReturn(2L);
        when(otherOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        User student = mock(User.class);
        when(student.getRole()).thenReturn(Role.STUDENT);
        when(student.getOrganization()).thenReturn(ownOrganization);

        when(organizationRepository.findByCode(otherOrganizationCode))
                .thenReturn(Optional.of(otherOrganization));
        when(userRepository.findByEmail("student@giet.edu"))
                .thenReturn(Optional.of(student));

        // Act & Assert
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.getOrganizationByCode(otherOrganizationCode)
        );
    }

    // 4. Unauthenticated user reads organization by code -> Denied
    @Test
    void shouldDenyUnauthenticatedUserFromReadingOrganizationByCode() {
        // Arrange
        String organizationCode = "GIET";

        // Act & Assert
        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> organizationService.getOrganizationByCode(organizationCode)
        );

        verifyNoInteractions(organizationRepository);
        verifyNoInteractions(userRepository);
    }
}
