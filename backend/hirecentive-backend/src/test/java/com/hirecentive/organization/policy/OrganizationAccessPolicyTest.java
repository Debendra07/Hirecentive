package com.hirecentive.organization.policy;

import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrganizationAccessPolicyTest {

    private final OrganizationAccessPolicy organizationAccessPolicy =
            new OrganizationAccessPolicy();

    // --- canRead() Tests ---

    @Test
    void shouldAllowReadWhenStatusIsActive() {
        assertTrue(organizationAccessPolicy.canRead(OrganizationStatus.ACTIVE));
    }

    @Test
    void shouldAllowReadWhenStatusIsInactive() {
        assertTrue(organizationAccessPolicy.canRead(OrganizationStatus.INACTIVE));
    }

    @Test
    void shouldDenyReadWhenStatusIsSuspended() {
        assertFalse(organizationAccessPolicy.canRead(OrganizationStatus.SUSPENDED));
    }

    @Test
    void shouldDenyReadWhenStatusIsNull() {
        assertFalse(organizationAccessPolicy.canRead(null));
    }

    // --- canLogin() Tests ---

    @Test
    void shouldAllowLoginWhenStatusIsActive() {
        assertTrue(organizationAccessPolicy.canLogin(OrganizationStatus.ACTIVE));
    }

    @Test
    void shouldAllowLoginWhenStatusIsInactive() {
        assertTrue(organizationAccessPolicy.canLogin(OrganizationStatus.INACTIVE));
    }

    @Test
    void shouldDenyLoginWhenStatusIsSuspended() {
        assertFalse(organizationAccessPolicy.canLogin(OrganizationStatus.SUSPENDED));
    }

    @Test
    void shouldDenyLoginWhenStatusIsNull() {
        assertFalse(organizationAccessPolicy.canLogin(null));
    }

    // --- canWrite() Tests ---

    @Test
    void shouldAllowWriteWhenStatusIsActive() {
        assertTrue(organizationAccessPolicy.canWrite(OrganizationStatus.ACTIVE));
    }

    @Test
    void shouldDenyWriteWhenStatusIsInactive() {
        assertFalse(organizationAccessPolicy.canWrite(OrganizationStatus.INACTIVE));
    }

    @Test
    void shouldDenyWriteWhenStatusIsSuspended() {
        assertFalse(organizationAccessPolicy.canWrite(OrganizationStatus.SUSPENDED));
    }

    @Test
    void shouldDenyWriteWhenStatusIsNull() {
        assertFalse(organizationAccessPolicy.canWrite(null));
    }

    // --- validateWriteAccess() Tests ---

    @Test
    void shouldNotThrowExceptionWhenValidatingWriteAccessForActiveStatus() {
        assertDoesNotThrow(() ->
                organizationAccessPolicy.validateWriteAccess(OrganizationStatus.ACTIVE)
        );
    }

    @Test
    void shouldThrowExceptionWhenValidatingWriteAccessForInactiveStatus() {
        OrganizationAccessDeniedException exception = assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateWriteAccess(OrganizationStatus.INACTIVE)
        );

        assertEquals(
                "Organization is not allowed to perform write operations.",
                exception.getMessage()
        );
    }

    @Test
    void shouldThrowExceptionWhenValidatingWriteAccessForSuspendedStatus() {
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateWriteAccess(OrganizationStatus.SUSPENDED)
        );
    }

    @Test
    void shouldThrowExceptionWhenValidatingWriteAccessForNullStatus() {
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateWriteAccess(null)
        );
    }

    // --- validateReadAccess() Tests ---

    @Test
    void shouldNotThrowExceptionWhenValidatingReadAccessForActiveStatus() {
        assertDoesNotThrow(() ->
                organizationAccessPolicy.validateReadAccess(OrganizationStatus.ACTIVE)
        );
    }

    @Test
    void shouldNotThrowExceptionWhenValidatingReadAccessForInactiveStatus() {
        assertDoesNotThrow(() ->
                organizationAccessPolicy.validateReadAccess(OrganizationStatus.INACTIVE)
        );
    }

    @Test
    void shouldThrowExceptionWhenValidatingReadAccessForSuspendedStatus() {
        OrganizationAccessDeniedException exception = assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateReadAccess(OrganizationStatus.SUSPENDED)
        );

        assertEquals(
                "Organization is not allowed to access existing records.",
                exception.getMessage()
        );
    }

    @Test
    void shouldThrowExceptionWhenValidatingReadAccessForNullStatus() {
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateReadAccess(null)
        );
    }

    // --- validateLoginAccess() Tests ---

    @Test
    void shouldNotThrowExceptionWhenValidatingLoginAccessForActiveStatus() {
        assertDoesNotThrow(() ->
                organizationAccessPolicy.validateLoginAccess(OrganizationStatus.ACTIVE)
        );
    }

    @Test
    void shouldNotThrowExceptionWhenValidatingLoginAccessForInactiveStatus() {
        assertDoesNotThrow(() ->
                organizationAccessPolicy.validateLoginAccess(OrganizationStatus.INACTIVE)
        );
    }

    @Test
    void shouldThrowExceptionWhenValidatingLoginAccessForSuspendedStatus() {
        OrganizationAccessDeniedException exception = assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateLoginAccess(OrganizationStatus.SUSPENDED)
        );

        assertEquals(
                "Organization is not allowed to log in.",
                exception.getMessage()
        );
    }

    @Test
    void shouldThrowExceptionWhenValidatingLoginAccessForNullStatus() {
        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationAccessPolicy.validateLoginAccess(null)
        );
    }
}
