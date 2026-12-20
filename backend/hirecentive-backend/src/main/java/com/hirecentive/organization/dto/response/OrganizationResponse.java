
package com.hirecentive.organization.dto.response;

import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;

import java.time.Instant;

public class OrganizationResponse {

    private final Long id;
    private final String name;
    private final String code;
    private final OrganizationStatus status;
    private final Instant createdAt;
    private final Instant updatedAt;

    public OrganizationResponse(
            Long id,
            String name,
            String code,
            OrganizationStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static OrganizationResponse from(Organization organization) {
        return new OrganizationResponse(
                organization.getId(),
                organization.getName(),
                organization.getCode(),
                organization.getStatus(),
                organization.getCreatedAt(),
                organization.getUpdatedAt()
        );
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public OrganizationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
