
package com.hirecentive.organization.exception;

public class OrganizationEmailDomainNotFoundException extends RuntimeException {

    public OrganizationEmailDomainNotFoundException(Long domainId) {
        super("Organization email domain not found with ID: " + domainId);
    }
}
