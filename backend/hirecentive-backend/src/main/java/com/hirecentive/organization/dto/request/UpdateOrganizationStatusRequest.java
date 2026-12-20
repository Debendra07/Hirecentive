
package com.hirecentive.organization.dto.request;

import com.hirecentive.organization.entity.OrganizationStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateOrganizationStatusRequest {

    @NotNull(message = "Organization status is required.")
    private OrganizationStatus status;

    public UpdateOrganizationStatusRequest() {
    }

    public OrganizationStatus getStatus() {
        return status;
    }

    public void setStatus(OrganizationStatus status) {
        this.status = status;
    }
}
