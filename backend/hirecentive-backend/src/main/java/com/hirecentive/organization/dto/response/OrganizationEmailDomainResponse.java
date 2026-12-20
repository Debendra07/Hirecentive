
package com.hirecentive.organization.dto.response;

import com.hirecentive.organization.entity.OrganizationEmailDomain;
import com.hirecentive.organization.entity.OrganizationDomainVerificationStatus;

import java.time.Instant;

public class OrganizationEmailDomainResponse {

    private final Long id;
    private final Long organizationId;
    private final String domain;
    private final OrganizationDomainVerificationStatus verificationStatus;
    private final int verificationAttempts;
    private final Instant lastVerificationAttemptAt;
    private final Instant verifiedAt;
    private final Instant createdAt;
    private final Instant updatedAt;

    public OrganizationEmailDomainResponse(
            Long id,
            Long organizationId,
            String domain,
            OrganizationDomainVerificationStatus verificationStatus,
            int verificationAttempts,
            Instant lastVerificationAttemptAt,
            Instant verifiedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.domain = domain;
        this.verificationStatus = verificationStatus;
        this.verificationAttempts = verificationAttempts;
        this.lastVerificationAttemptAt = lastVerificationAttemptAt;
        this.verifiedAt = verifiedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static OrganizationEmailDomainResponse from(
            OrganizationEmailDomain emailDomain
    ) {
        return new OrganizationEmailDomainResponse(
                emailDomain.getId(),
                emailDomain.getOrganization().getId(),
                emailDomain.getDomain(),
                emailDomain.getVerificationStatus(),
                emailDomain.getVerificationAttempts(),
                emailDomain.getLastVerificationAttemptAt(),
                emailDomain.getVerifiedAt(),
                emailDomain.getCreatedAt(),
                emailDomain.getUpdatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public String getDomain() {
        return domain;
    }

    public OrganizationDomainVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public int getVerificationAttempts() {
        return verificationAttempts;
    }

    public Instant getLastVerificationAttemptAt() {
        return lastVerificationAttemptAt;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
