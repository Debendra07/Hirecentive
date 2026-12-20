
package com.hirecentive.organization.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AddOrganizationEmailDomainRequest {

    @NotBlank(message = "Email domain is required")
    @Size(max = 150, message = "Email domain cannot exceed 150 characters")
    private String domain;

    public AddOrganizationEmailDomainRequest() {
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }
}
