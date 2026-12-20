
package com.hirecentive.organization.exception;

public class DuplicateOrganizationEmailDomainException extends RuntimeException {

    public DuplicateOrganizationEmailDomainException(String domain) {
        super("Organization email domain already exists: " + domain);
    }
}
