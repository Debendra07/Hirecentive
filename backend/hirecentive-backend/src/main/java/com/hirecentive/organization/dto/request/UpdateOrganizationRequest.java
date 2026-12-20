
package com.hirecentive.organization.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UpdateOrganizationRequest {

    @NotBlank(message = "Organization name is required.")
    @Size(max = 200, message = "Organization name cannot exceed 200 characters.")
    private String name;

    @NotBlank(message = "Organization code is required.")
    @Size(max = 50, message = "Organization code cannot exceed 50 characters.")
    private String code;

    public UpdateOrganizationRequest() {
    }

    public UpdateOrganizationRequest(String name, String code) {
        this.name = name;
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
