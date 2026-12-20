
package com.hirecentive.organization.service;

import com.hirecentive.organization.dto.request.UpdateOrganizationRequest;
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
class OrganizationServiceUpdateSecurityTest {

    @Autowired
    private OrganizationService organizationService;

    @MockitoBean
    private OrganizationRepository organizationRepository;

    // TEST 1: SUPER_ADMIN can update organization
    @Test
    @WithMockUser(roles = "SUPER_ADMIN")
    void shouldAllowSuperAdminToUpdateOrganization() {

        Long organizationId = 3L;

        UpdateOrganizationRequest request = new UpdateOrganizationRequest(
                "GIET University Updated",
                "GIET"
        );

        Organization existingOrganization = new Organization();
        existingOrganization.setName("GIET University");
        existingOrganization.setCode("GIET");
        existingOrganization.setStatus(OrganizationStatus.ACTIVE);

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(existingOrganization));

        when(organizationRepository.existsByCodeAndIdNot("GIET", organizationId))
                .thenReturn(false);

        when(organizationRepository.save(any(Organization.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrganizationResponse response =
                organizationService.updateOrganization(organizationId, request);

        assertNotNull(response);
        assertEquals("GIET University Updated", response.getName());
        assertEquals("GIET", response.getCode());

        verify(organizationRepository).save(any(Organization.class));
    }

    // TEST 2: STUDENT cannot update organization
    @Test
    @WithMockUser(roles = "STUDENT")
    void shouldDenyStudentFromUpdatingOrganization() {

        Long organizationId = 3L;

        UpdateOrganizationRequest request = new UpdateOrganizationRequest(
                "GIET University Updated",
                "GIET"
        );

        assertThrows(
                AccessDeniedException.class,
                () -> organizationService.updateOrganization(organizationId, request)
        );

        verifyNoInteractions(organizationRepository);
    }

    // TEST 3: Unauthenticated user cannot update organization
    @Test
    void shouldDenyUnauthenticatedUserFromUpdatingOrganization() {

        Long organizationId = 3L;

        UpdateOrganizationRequest request = new UpdateOrganizationRequest(
                "GIET University Updated",
                "GIET"
        );

        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> organizationService.updateOrganization(organizationId, request)
        );

        verifyNoInteractions(organizationRepository);
    }
}
