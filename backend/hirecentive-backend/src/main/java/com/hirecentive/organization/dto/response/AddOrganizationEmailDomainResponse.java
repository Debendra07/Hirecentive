
package com.hirecentive.organization.dto.response;

import com.hirecentive.organization.entity.OrganizationDomainVerificationStatus;
import com.hirecentive.organization.entity.OrganizationEmailDomain;
import com.hirecentive.organization.entity.OrganizationDomainVerificationStatus;
import com.hirecentive.organization.entity.OrganizationEmailDomain;


public class AddOrganizationEmailDomainResponse {

    private final Long id;
    private final String domain;
    private final OrganizationDomainVerificationStatus verificationStatus;
    private final String dnsRecordName;
    private final String dnsRecordValue;

    // Constructor
    public AddOrganizationEmailDomainResponse(
            OrganizationEmailDomain emailDomain,
            String rawToken
    ) {
        this.id = emailDomain.getId();
        this.domain = emailDomain.getDomain();
        this.verificationStatus = emailDomain.getVerificationStatus();

        this.dnsRecordName =
                "_hirecentive-verification." + emailDomain.getDomain();

        this.dnsRecordValue =
                "hirecentive-verification=" + rawToken;
    }

    // Getters
    public Long getId() {
        return id;
    }

    public String getDomain() {
        return domain;
    }

    public OrganizationDomainVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public String getDnsRecordName() {
        return dnsRecordName;
    }

    public String getDnsRecordValue() {
        return dnsRecordValue;
    }
}
