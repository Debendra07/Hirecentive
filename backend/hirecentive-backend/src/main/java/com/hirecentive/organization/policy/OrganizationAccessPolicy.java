
package com.hirecentive.organization.policy;

import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import com.hirecentive.user.entity.Role;
import com.hirecentive.user.entity.User;

import org.springframework.stereotype.Component;

@Component
public class OrganizationAccessPolicy {

    public boolean canLogin(OrganizationStatus status) {
        return status == OrganizationStatus.ACTIVE
                || status == OrganizationStatus.INACTIVE;
    }

    public boolean canRead(OrganizationStatus status) {
        return status == OrganizationStatus.ACTIVE
                || status == OrganizationStatus.INACTIVE;
    }

    public boolean canWrite(OrganizationStatus status) {
        return status == OrganizationStatus.ACTIVE;
    }

    public void validateWriteAccess(OrganizationStatus status) {
        if (!canWrite(status)) {
            throw new OrganizationAccessDeniedException(
                    "Organization is not allowed to perform write operations."
            );
        }
    }

    public void validateReadAccess(OrganizationStatus status) {
        if (!canRead(status)) {
            throw new OrganizationAccessDeniedException(
                    "Organization is not allowed to access existing records."
            );
        }
    }

    public void validateLoginAccess(OrganizationStatus status) {
        if (!canLogin(status)) {
            throw new OrganizationAccessDeniedException(
                    "Organization is not allowed to log in."
            );
        }
    }

    // Validate organization-level read access and tenant isolation
    public void validateOrganizationReadAccess(
            User currentUser,
            Organization targetOrganization
    ) {

        if (currentUser == null || targetOrganization == null) {
            throw new OrganizationAccessDeniedException(
                    "Access denied to organization records."
            );
        }

        // 1. Check organization status for every user
        validateReadAccess(targetOrganization.getStatus());

        // 2. SUPER_ADMIN can access any organization
        if (currentUser.getRole() == Role.SUPER_ADMIN) {
            return;
        }

        // 3. Verify tenant ownership
        boolean belongsToOrganization =
                currentUser.getOrganization() != null
                        && currentUser.getOrganization().getId() != null
                        && currentUser.getOrganization().getId()
                        .equals(targetOrganization.getId());

        if (!belongsToOrganization) {
            throw new OrganizationAccessDeniedException(
                    "You do not have permission to access this organization."
            );
        }
    }

    public void validateOrganizationWriteAccess(
            User currentUser,
            Organization targetOrganization
    ) {

        if (currentUser == null || targetOrganization == null) {
            throw new OrganizationAccessDeniedException(
                    "Access denied to organization records."
            );
        }

        // Check whether the organization is allowed to perform writes.
        validateWriteAccess(targetOrganization.getStatus());

        // SUPER_ADMIN can manage any organization.
        if (currentUser.getRole() == Role.SUPER_ADMIN) {
            return;
        }

        // Verify tenant ownership.
        boolean belongsToOrganization =
                currentUser.getOrganization() != null
                        && currentUser.getOrganization().getId() != null
                        && currentUser.getOrganization().getId()
                        .equals(targetOrganization.getId());

        if (!belongsToOrganization) {
            throw new OrganizationAccessDeniedException(
                    "You do not have permission to modify this organization."
            );
        }
    }
}
