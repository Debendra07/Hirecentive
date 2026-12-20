package com.hirecentive.organization.service;

import com.hirecentive.organization.dto.request.UpdateOrganizationStatusRequest;
import com.hirecentive.organization.dto.response.OrganizationResponse;
import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.repository.OrganizationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
class OrganizationServiceStatusSecurityTest {

    @Autowired
    private OrganizationService organizationService;

    @MockitoBean
    private OrganizationRepository organizationRepository;

    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldAllowSuperAdminToUpdateOrganizationStatus() {
        // Arrange
        Long organizationId = 3L;

        Organization existingOrganization = new Organization();
        existingOrganization.setName("GIET University");
        existingOrganization.setCode("GIET");
        existingOrganization.setStatus(OrganizationStatus.ACTIVE);

        UpdateOrganizationStatusRequest request = new UpdateOrganizationStatusRequest();
        request.setStatus(OrganizationStatus.SUSPENDED);

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(existingOrganization));

        when(organizationRepository.save(any(Organization.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        OrganizationResponse response =
                organizationService.updateOrganizationStatus(organizationId, request);

        // Assert
        assertNotNull(response);
        assertEquals(OrganizationStatus.SUSPENDED, response.getStatus());
        verify(organizationRepository).save(argThat(organization ->
                organization.getStatus() == OrganizationStatus.SUSPENDED
        ));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void shouldDenyStudentFromUpdatingOrganizationStatus() {
        // Arrange
        Long organizationId = 3L;

        UpdateOrganizationStatusRequest request = new UpdateOrganizationStatusRequest();
        request.setStatus(OrganizationStatus.SUSPENDED);

        // Act & Assert
        assertThrows(
                AccessDeniedException.class,
                () -> organizationService.updateOrganizationStatus(organizationId, request)
        );

        verifyNoInteractions(organizationRepository);
    }

    @Test
    void shouldDenyUnauthenticatedUserFromUpdatingOrganizationStatus() {
        // Arrange
        Long organizationId = 3L;

        UpdateOrganizationStatusRequest request = new UpdateOrganizationStatusRequest();
        request.setStatus(OrganizationStatus.SUSPENDED);

        // Act & Assert
        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> organizationService.updateOrganizationStatus(organizationId, request)
        );

        verifyNoInteractions(organizationRepository);
    }
}
