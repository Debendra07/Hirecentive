
package com.hirecentive.organization.exception;

public class DuplicateOrganizationCodeException extends RuntimeException {

    public DuplicateOrganizationCodeException(String code) {
        super("Organization code '" + code + "' already exists.");
    }
}
