package com.hirecentive.organization.service;

import com.hirecentive.organization.dto.response.OrganizationResponse;
import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.repository.OrganizationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class OrganizationServiceListSecurityTest {

    @Autowired
    private OrganizationService organizationService;

    @MockitoBean
    private OrganizationRepository organizationRepository;

    // 1. SUPER_ADMIN requests organization list -> Allowed
    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldAllowSuperAdminToGetAllOrganizations() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        Organization organization = new Organization();
        organization.setName("GIET University");
        organization.setCode("GIET");
        organization.setStatus(OrganizationStatus.ACTIVE);

        Page<Organization> organizationPage =
                new PageImpl<>(List.of(organization), pageable, 1);

        when(organizationRepository.findAll(pageable))
                .thenReturn(organizationPage);

        // Act
        Page<OrganizationResponse> response =
                organizationService.getAllOrganizations(pageable);

        // Assert
        assertNotNull(response);
        assertEquals(1, response.getTotalElements());
        assertEquals("GIET", response.getContent().get(0).getCode());
        verify(organizationRepository).findAll(pageable);
    }

    // 2. STUDENT requests organization list -> Access denied
    @Test
    @WithMockUser(roles = "STUDENT")
    void shouldDenyStudentFromGettingAllOrganizations() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act & Assert
        assertThrows(
                AccessDeniedException.class,
                () -> organizationService.getAllOrganizations(pageable)
        );

        verifyNoInteractions(organizationRepository);
    }

    // 3. Unauthenticated user requests organization list -> Authentication denied
    @Test
    void shouldDenyUnauthenticatedUserFromGettingAllOrganizations() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act & Assert
        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> organizationService.getAllOrganizations(pageable)
        );

        verifyNoInteractions(organizationRepository);
    }
}
