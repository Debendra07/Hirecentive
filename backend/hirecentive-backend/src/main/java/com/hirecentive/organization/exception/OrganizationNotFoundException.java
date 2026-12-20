
package com.hirecentive.organization.exception;

public class OrganizationNotFoundException extends RuntimeException {

    public OrganizationNotFoundException(Long id) {
        super("Organization with ID '" + id + "' was not found.");
    }

    public OrganizationNotFoundException(String code) {
        super("Organization with code '" + code + "' was not found.");
    }
}
