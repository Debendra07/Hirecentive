package com.hirecentive.organization.policy;

import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import com.hirecentive.user.entity.Role;
import com.hirecentive.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrganizationAccessPolicyTenantTest {

    private final OrganizationAccessPolicy organizationAccessPolicy =
            new OrganizationAccessPolicy();

    // 1. SUPER_ADMIN can access another ACTIVE organization
    @Test
    void shouldAllowSuperAdminToAccessAnotherActiveOrganization() {
        // Arrange
        User superAdmin = mock(User.class);
        when(superAdmin.getRole()).thenReturn(Role.SUPER_ADMIN);

        Organization targetOrganization = mock(Organization.class);
        when(targetOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        // Act & Assert
        assertDoesNotThrow(() ->
                organizationAccessPolicy.validateOrganizationReadAccess(
                        superAdmin,
                        targetOrganization
                )
        );
    }

    // 2. STUDENT can access their own ACTIVE organization
    @Test
    void shouldAllowStudentToAccessOwnActiveOrganization() {
        // Arrange
        Organization ownOrganization = mock(Organization.class);
        when(ownOrganization.getId()).thenReturn(1L);
        when(ownOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        User student = mock(User.class);
        when(student.getRole()).thenReturn(Role.STUDENT);
        when(student.getOrganization()).thenReturn(ownOrganization);

        // Act & Assert
        assertDoesNotThrow(() ->
                organizationAccessPolicy.validateOrganizationReadAccess(
                        student,
                        ownOrganization
                )
        );
    }

    // 3. STUDENT cannot access another organization's records
    @Test
    void shouldDenyStudentFromAccessingAnotherOrganization() {
        // Arrange
        Organization studentOrganization = mock(Organization.class);
        when(studentOrganization.getId()).thenReturn(1L);

        Organization otherOrganization = mock(Organization.class);
        when(otherOrganization.getId()).thenReturn(2L);
        when(otherOrganization.getStatus()).thenReturn(OrganizationStatus.ACTIVE);

        User student = mock(User.class);
        when(student.getRole()).thenReturn(Role.STUDENT);
        when(student.getOrganization()).thenReturn(studentOrganization);

        // Act & Assert
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateOrganizationReadAccess(
                        student,
                        otherOrganization
                )
        );
    }

    // 4. SUPER_ADMIN cannot access a SUSPENDED organization
    @Test
    void shouldDenySuperAdminFromAccessingSuspendedOrganization() {
        // Arrange
        User superAdmin = mock(User.class);
        when(superAdmin.getRole()).thenReturn(Role.SUPER_ADMIN);

        Organization suspendedOrganization = mock(Organization.class);
        when(suspendedOrganization.getStatus())
                .thenReturn(OrganizationStatus.SUSPENDED);

        // Act & Assert
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateOrganizationReadAccess(
                        superAdmin,
                        suspendedOrganization
                )
        );
    }

    // 5. Null user is rejected
    @Test
    void shouldRejectNullUser() {
        // Arrange
        Organization targetOrganization = mock(Organization.class);

        // Act & Assert
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateOrganizationReadAccess(
                        null,
                        targetOrganization
                )
        );
    }

    @Test
    void shouldRejectNullTargetOrganization() {
        User student = mock(User.class);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateOrganizationReadAccess(
                        student,
                        null
                )
        );
    }
}
