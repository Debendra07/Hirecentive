
package com.hirecentive.organization.service;

import com.hirecentive.organization.dto.response.AddOrganizationEmailDomainResponse;
import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationDomainVerificationStatus;
import com.hirecentive.organization.entity.OrganizationEmailDomain;
import com.hirecentive.organization.exception.DuplicateOrganizationEmailDomainException;
import com.hirecentive.organization.exception.OrganizationEmailDomainNotFoundException;
import com.hirecentive.organization.exception.OrganizationNotFoundException;
import com.hirecentive.organization.repository.OrganizationEmailDomainRepository;
import com.hirecentive.organization.repository.OrganizationRepository;
import com.hirecentive.organization.policy.OrganizationAccessPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hirecentive.user.entity.User;
import com.hirecentive.user.service.CurrentUserService;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationEmailDomainServiceTest {

    @Mock
    private OrganizationEmailDomainRepository organizationEmailDomainRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private DnsVerificationService dnsVerificationService;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private OrganizationAccessPolicy organizationAccessPolicy;

    @InjectMocks
    private OrganizationEmailDomainService organizationEmailDomainService;

    private Organization organization;

    private void mockAuthorizedUser() {

        User currentUser = mock(User.class);

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        doNothing().when(organizationAccessPolicy)
                .validateOrganizationWriteAccess(
                        currentUser,
                        organization
                );
    }

    private void mockAuthorizedReadUser() {

        User currentUser = mock(User.class);

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        doNothing().when(organizationAccessPolicy)
                .validateOrganizationReadAccess(
                        currentUser,
                        organization
                );
    }

    @BeforeEach
    void setUp() {
        organization = mock(Organization.class);
        lenient().when(organization.getId()).thenReturn(1L);

        User authorizedUser = mock(User.class);
        lenient().when(currentUserService.getCurrentUser())
                .thenReturn(authorizedUser);
        lenient().doNothing().when(organizationAccessPolicy)
                .validateOrganizationWriteAccess(authorizedUser, organization);
        lenient().doNothing().when(organizationAccessPolicy)
                .validateOrganizationReadAccess(authorizedUser, organization);
    }

    // Test 1: Successfully add domain
    @Test
    void addDomain_shouldSaveDomainSuccessfully() {

        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        when(organizationEmailDomainRepository.existsByDomainIgnoreCase("giet.edu"))
                .thenReturn(false);

        when(organizationEmailDomainRepository.save(any(OrganizationEmailDomain.class)))
                .thenAnswer(invocation -> {
                    OrganizationEmailDomain savedDomain = invocation.getArgument(0);
                    // Simulate database-generated ID
                    return savedDomain;
                });

        AddOrganizationEmailDomainResponse result =
                organizationEmailDomainService.addDomain(1L, "giet.edu");

        assertNotNull(result);
        assertEquals("giet.edu", result.getDomain());
        assertEquals(
                OrganizationDomainVerificationStatus.PENDING,
                result.getVerificationStatus()
        );
        assertEquals(
                "_hirecentive-verification.giet.edu",
                result.getDnsRecordName()
        );
        assertTrue(result.getDnsRecordValue()
                .startsWith("hirecentive-verification="));

        verify(organizationEmailDomainRepository)
                .save(any(OrganizationEmailDomain.class));
    }

    // Test 2: Organization does not exist
    @Test
    void addDomain_shouldThrowExceptionWhenOrganizationDoesNotExist() {

        when(organizationRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationNotFoundException.class,
                () -> organizationEmailDomainService.addDomain(99L, "giet.edu")
        );

        verify(organizationEmailDomainRepository, never())
                .save(any(OrganizationEmailDomain.class));
    }

    // Test 3: Domain already exists
    @Test
    void addDomain_shouldThrowExceptionWhenDomainAlreadyExists() {

        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        when(organizationEmailDomainRepository.existsByDomainIgnoreCase("giet.edu"))
                .thenReturn(true);

        assertThrows(
                DuplicateOrganizationEmailDomainException.class,
                () -> organizationEmailDomainService.addDomain(1L, "giet.edu")
        );

        verify(organizationEmailDomainRepository, never())
                .save(any(OrganizationEmailDomain.class));
    }

    // Test 4: Invalid domain format
    @Test
    void addDomain_shouldThrowExceptionWhenDomainIsInvalid() {

        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        assertThrows(
                IllegalArgumentException.class,
                () -> organizationEmailDomainService.addDomain(1L, "invalid_domain")
        );

        verify(organizationEmailDomainRepository, never())
                .save(any(OrganizationEmailDomain.class));
    }

    // Test 5: Normalize domain before saving
    @Test
    void addDomain_shouldNormalizeDomainBeforeSaving() {

        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        when(organizationEmailDomainRepository.existsByDomainIgnoreCase("giet.edu"))
                .thenReturn(false);

        when(organizationEmailDomainRepository.save(any(OrganizationEmailDomain.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AddOrganizationEmailDomainResponse result =
                organizationEmailDomainService.addDomain(1L, "  GIET.EDU  ");

        assertEquals("giet.edu", result.getDomain());

        verify(organizationEmailDomainRepository)
                .existsByDomainIgnoreCase("giet.edu");

        verify(organizationEmailDomainRepository)
                .save(any(OrganizationEmailDomain.class));
    }

    // Test 6: Successfully retrieve organization domains
    @Test
    void getDomainsByOrganization_shouldReturnDomainsSuccessfully() {

        OrganizationEmailDomain domain = new OrganizationEmailDomain();
        domain.setOrganization(organization);
        domain.setDomain("giet.edu");
        mockAuthorizedReadUser();

        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        when(organizationEmailDomainRepository.findAllByOrganizationId(1L))
                .thenReturn(java.util.List.of(domain));

        var result =
                organizationEmailDomainService.getDomainsByOrganization(1L);

        assertEquals(1, result.size());
        assertEquals("giet.edu", result.get(0).getDomain());

        verify(organizationEmailDomainRepository)
                .findAllByOrganizationId(1L);
    }

    // Test 7: Return empty list when no domains exist
    @Test
    void getDomainsByOrganization_shouldReturnEmptyListWhenNoDomainsExist() {

        // Arrange
        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        mockAuthorizedReadUser();

        when(organizationEmailDomainRepository.findAllByOrganizationId(1L))
                .thenReturn(java.util.Collections.emptyList());

        // Act
        var result =
                organizationEmailDomainService.getDomainsByOrganization(1L);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(organizationAccessPolicy).validateOrganizationReadAccess(
                any(User.class),
                org.mockito.ArgumentMatchers.eq(organization)
        );

        verify(organizationEmailDomainRepository)
                .findAllByOrganizationId(1L);
    }

    // Test 8: Organization does not exist
    @Test
    void getDomainsByOrganization_shouldThrowExceptionWhenOrganizationDoesNotExist() {

        when(organizationRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationNotFoundException.class,
                () -> organizationEmailDomainService.getDomainsByOrganization(99L)
        );

        verify(organizationEmailDomainRepository, never())
                .findAllByOrganizationId(99L);
    }


    @Test
    void verifyDomainOwnership_shouldVerifyDomainWhenDnsTokenMatches() {

        // Arrange: Create a pending domain
        OrganizationEmailDomain domain = new OrganizationEmailDomain();


        mockAuthorizedUser();
        domain.setOrganization(organization);
        domain.setDomain("giet.edu");
        domain.setVerificationStatus(
                OrganizationDomainVerificationStatus.PENDING
        );
        domain.setVerificationAttempts(0);

        // Known raw token for this test
        String rawToken = "test-verification-token";

        // Generate SHA-256 hash of the known token
        String tokenHash;

        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");

            byte[] hashedBytes = digest.digest(
                    rawToken.getBytes(
                            java.nio.charset.StandardCharsets.UTF_8
                    )
            );

            tokenHash = java.util.HexFormat.of().formatHex(hashedBytes);

        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }

        domain.setVerificationTokenHash(tokenHash);

        // Mock repository lookup
        when(organizationEmailDomainRepository.findById(1L))
                .thenReturn(Optional.of(domain));

        // Mock DNS TXT record lookup
        when(dnsVerificationService.lookupTxtRecords(
                "_hirecentive-verification.giet.edu"
        )).thenReturn(List.of(
                "hirecentive-verification=" + rawToken
        ));

        when(organizationEmailDomainRepository.save(
                any(OrganizationEmailDomain.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        // Act: Verify domain ownership
        boolean result =
                organizationEmailDomainService.verifyDomainOwnership(1L, 1L);

        // Assert: Verification succeeded
        assertTrue(result);

        assertEquals(
                OrganizationDomainVerificationStatus.VERIFIED,
                domain.getVerificationStatus()
        );

        assertEquals(1, domain.getVerificationAttempts());

        assertNotNull(domain.getLastVerificationAttemptAt());
        assertNotNull(domain.getVerifiedAt());

        verify(dnsVerificationService).lookupTxtRecords(
                "_hirecentive-verification.giet.edu"
        );

        verify(organizationEmailDomainRepository)
                .save(domain);
    }


    @Test
    void verifyDomainOwnership_shouldRemainPendingWhenDnsRecordIsMissing() {

        // Arrange: Create a pending domain
        OrganizationEmailDomain domain = new OrganizationEmailDomain();

        domain.setOrganization(organization);
        domain.setDomain("giet.edu");
        domain.setVerificationStatus(
                OrganizationDomainVerificationStatus.PENDING
        );
        domain.setVerificationAttempts(0);
        domain.setVerificationTokenHash("valid-stored-hash");

        when(organizationEmailDomainRepository.findById(1L))
                .thenReturn(Optional.of(domain));

        // DNS returns no TXT records
        when(dnsVerificationService.lookupTxtRecords(
                "_hirecentive-verification.giet.edu"
        )).thenReturn(java.util.Collections.emptyList());

        when(organizationEmailDomainRepository.save(
                any(OrganizationEmailDomain.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        boolean result =
                organizationEmailDomainService.verifyDomainOwnership(1L, 1L);

        // Assert
        assertFalse(result);

        assertEquals(
                OrganizationDomainVerificationStatus.PENDING,
                domain.getVerificationStatus()
        );

        assertEquals(1, domain.getVerificationAttempts());

        assertNotNull(domain.getLastVerificationAttemptAt());

        assertNull(domain.getVerifiedAt());

        verify(dnsVerificationService).lookupTxtRecords(
                "_hirecentive-verification.giet.edu"
        );

        verify(organizationEmailDomainRepository).save(domain);
    }


    @Test
    void verifyDomainOwnership_shouldRemainPendingWhenDnsTokenDoesNotMatch() {

        // Arrange
        OrganizationEmailDomain domain = new OrganizationEmailDomain();

        domain.setOrganization(organization);
        domain.setDomain("giet.edu");
        domain.setVerificationStatus(
                OrganizationDomainVerificationStatus.PENDING
        );
        domain.setVerificationAttempts(0);
        domain.setVerificationTokenHash("valid-stored-hash");

        when(organizationEmailDomainRepository.findById(1L))
                .thenReturn(Optional.of(domain));

        // DNS returns an incorrect token
        when(dnsVerificationService.lookupTxtRecords(
                "_hirecentive-verification.giet.edu"
        )).thenReturn(List.of(
                "hirecentive-verification=incorrect-token"
        ));

        when(organizationEmailDomainRepository.save(
                any(OrganizationEmailDomain.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        boolean result =
                organizationEmailDomainService.verifyDomainOwnership(1L, 1L);

        // Assert
        assertFalse(result);

        assertEquals(
                OrganizationDomainVerificationStatus.PENDING,
                domain.getVerificationStatus()
        );

        assertEquals(1, domain.getVerificationAttempts());

        assertNotNull(domain.getLastVerificationAttemptAt());

        assertNull(domain.getVerifiedAt());

        verify(dnsVerificationService).lookupTxtRecords(
                "_hirecentive-verification.giet.edu"
        );

        verify(organizationEmailDomainRepository).save(domain);
    }


    @Test
    void verifyDomainOwnership_shouldRemainPendingWhenDnsLookupFails() {

        // Arrange
        OrganizationEmailDomain domain = new OrganizationEmailDomain();

        domain.setOrganization(organization);
        domain.setDomain("giet.edu");
        domain.setVerificationStatus(
                OrganizationDomainVerificationStatus.PENDING
        );
        domain.setVerificationAttempts(0);
        domain.setVerificationTokenHash("valid-stored-hash");

        when(organizationEmailDomainRepository.findById(1L))
                .thenReturn(Optional.of(domain));

        // Simulate DNS lookup failure
        when(dnsVerificationService.lookupTxtRecords(
                "_hirecentive-verification.giet.edu"
        )).thenThrow(
                new IllegalStateException("DNS server unavailable")
        );

        when(organizationEmailDomainRepository.save(
                any(OrganizationEmailDomain.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        boolean result =
                organizationEmailDomainService.verifyDomainOwnership(1L, 1L);

        // Assert
        assertFalse(result);

        assertEquals(
                OrganizationDomainVerificationStatus.PENDING,
                domain.getVerificationStatus()
        );

        assertEquals(1, domain.getVerificationAttempts());

        assertNotNull(domain.getLastVerificationAttemptAt());

        assertNull(domain.getVerifiedAt());

        verify(dnsVerificationService).lookupTxtRecords(
                "_hirecentive-verification.giet.edu"
        );

        verify(organizationEmailDomainRepository).save(domain);
    }


    @Test
    void verifyDomainOwnership_shouldReturnTrueWhenDomainIsAlreadyVerified() {

        // Arrange
        OrganizationEmailDomain domain = new OrganizationEmailDomain();

        domain.setOrganization(organization);
        domain.setDomain("giet.edu");
        domain.setVerificationStatus(
                OrganizationDomainVerificationStatus.VERIFIED
        );
        domain.setVerificationAttempts(2);
        domain.setVerifiedAt(Instant.now());

        when(organizationEmailDomainRepository.findById(1L))
                .thenReturn(Optional.of(domain));

        // Act
        boolean result =
                organizationEmailDomainService.verifyDomainOwnership(1L, 1L);

        // Assert
        assertTrue(result);

        assertEquals(
                OrganizationDomainVerificationStatus.VERIFIED,
                domain.getVerificationStatus()
        );

        assertEquals(2, domain.getVerificationAttempts());

        // DNS must not be queried again
        verifyNoInteractions(dnsVerificationService);

        // No unnecessary database save
        verify(organizationEmailDomainRepository, never())
                .save(any(OrganizationEmailDomain.class));
    }


    @Test
    void verifyDomainOwnership_shouldThrowExceptionWhenDomainDoesNotExist() {

        // Arrange
        when(organizationEmailDomainRepository.findById(99L))
                .thenReturn(Optional.empty());

        // Act and Assert
        assertThrows(
                OrganizationEmailDomainNotFoundException.class,
                () -> organizationEmailDomainService.verifyDomainOwnership(1L, 99L)
        );

        // DNS should never be called
        verifyNoInteractions(dnsVerificationService);

        // Database should not be modified
        verify(organizationEmailDomainRepository, never())
                .save(any(OrganizationEmailDomain.class));
    }


    @Test
    void verifyDomainOwnership_shouldRemainPendingWhenTokenHashIsMissing() {

        // Arrange
        OrganizationEmailDomain domain = new OrganizationEmailDomain();

        domain.setOrganization(organization);
        domain.setDomain("giet.edu");
        domain.setVerificationStatus(
                OrganizationDomainVerificationStatus.PENDING
        );
        domain.setVerificationAttempts(0);

        // Simulate a legacy domain without a verification token
        domain.setVerificationTokenHash(null);

        when(organizationEmailDomainRepository.findById(1L))
                .thenReturn(Optional.of(domain));

        when(organizationEmailDomainRepository.save(
                any(OrganizationEmailDomain.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        boolean result =
                organizationEmailDomainService.verifyDomainOwnership(1L, 1L);

        // Assert
        assertFalse(result);

        assertEquals(
                OrganizationDomainVerificationStatus.PENDING,
                domain.getVerificationStatus()
        );

        assertEquals(1, domain.getVerificationAttempts());

        assertNotNull(domain.getLastVerificationAttemptAt());

        assertNull(domain.getVerifiedAt());

        // DNS should not be called without a stored token hash
        verifyNoInteractions(dnsVerificationService);

        verify(organizationEmailDomainRepository).save(domain);
    }

    @Test
    void addDomain_shouldThrowExceptionWhenUserDoesNotHaveWriteAccess() {

        // Arrange
        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        User currentUser = mock(User.class);

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        doThrow(new com.hirecentive.organization.exception.OrganizationAccessDeniedException(
                "You do not have permission to modify this organization."
        )).when(organizationAccessPolicy)
                .validateOrganizationWriteAccess(
                        currentUser,
                        organization
                );

        // Act and Assert
        assertThrows(
                com.hirecentive.organization.exception.OrganizationAccessDeniedException.class,
                () -> organizationEmailDomainService.addDomain(1L, "giet.edu")
        );

        // Domain must never be saved.
        verify(organizationEmailDomainRepository, never())
                .save(any(OrganizationEmailDomain.class));
    }

    @Test
    void addDomain_shouldCreateDomainWhenUserHasWriteAccess() {

        // Arrange
        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        mockAuthorizedUser();

        when(organizationEmailDomainRepository.existsByDomainIgnoreCase("giet.edu"))
                .thenReturn(false);

        when(organizationEmailDomainRepository.save(
                any(OrganizationEmailDomain.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        AddOrganizationEmailDomainResponse result =
                organizationEmailDomainService.addDomain(1L, "giet.edu");

        // Assert
        assertNotNull(result);
        assertEquals("giet.edu", result.getDomain());

        verify(organizationAccessPolicy).validateOrganizationWriteAccess(
                any(User.class),
                org.mockito.ArgumentMatchers.eq(organization)
        );

        verify(organizationEmailDomainRepository)
                .save(any(OrganizationEmailDomain.class));
    }

    @Test
    void getDomainsByOrganization_shouldThrowExceptionWhenUserDoesNotHaveReadAccess() {

        // Arrange
        when(organizationRepository.findById(1L))
                .thenReturn(Optional.of(organization));

        User currentUser = mock(User.class);

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        doThrow(new com.hirecentive.organization.exception.OrganizationAccessDeniedException(
                "You do not have permission to access this organization."
        )).when(organizationAccessPolicy)
                .validateOrganizationReadAccess(
                        currentUser,
                        organization
                );

        // Act and Assert
        assertThrows(
                com.hirecentive.organization.exception.OrganizationAccessDeniedException.class,
                () -> organizationEmailDomainService.getDomainsByOrganization(1L)
        );

        // Repository must not retrieve domains.
        verify(organizationEmailDomainRepository, never())
                .findAllByOrganizationId(1L);
    }


    @Test
    void verifyDomainOwnership_shouldThrowExceptionWhenDomainBelongsToDifferentOrganization() {

        Organization otherOrganization = mock(Organization.class);
        when(otherOrganization.getId()).thenReturn(2L);

        OrganizationEmailDomain domain = new OrganizationEmailDomain();
        domain.setOrganization(otherOrganization);
        domain.setDomain("other.edu");
        domain.setVerificationStatus(OrganizationDomainVerificationStatus.PENDING);

        when(organizationEmailDomainRepository.findById(1L))
                .thenReturn(Optional.of(domain));

        assertThrows(
                OrganizationEmailDomainNotFoundException.class,
                () -> organizationEmailDomainService.verifyDomainOwnership(1L, 1L)
        );

        verifyNoInteractions(currentUserService);
        verifyNoInteractions(dnsVerificationService);
        verify(organizationEmailDomainRepository, never())
                .save(any(OrganizationEmailDomain.class));
    }

    @Test
    void verifyDomainOwnership_shouldThrowExceptionWhenUserDoesNotHaveWriteAccess() {

        // Arrange
        OrganizationEmailDomain domain = new OrganizationEmailDomain();

        domain.setOrganization(organization);
        domain.setDomain("giet.edu");

        domain.setVerificationStatus(
                OrganizationDomainVerificationStatus.PENDING
        );

        when(organizationEmailDomainRepository.findById(1L))
                .thenReturn(Optional.of(domain));

        User currentUser = mock(User.class);

        when(currentUserService.getCurrentUser())
                .thenReturn(currentUser);

        doThrow(new com.hirecentive.organization.exception.OrganizationAccessDeniedException(
                "You do not have permission to modify this organization."
        )).when(organizationAccessPolicy)
                .validateOrganizationWriteAccess(
                        currentUser,
                        organization
                );

        // Act and Assert
        assertThrows(
                com.hirecentive.organization.exception.OrganizationAccessDeniedException.class,
                () -> organizationEmailDomainService.verifyDomainOwnership(1L, 1L)
        );

        // DNS must never be called.
        verifyNoInteractions(dnsVerificationService);

        // Database must not be modified.
        verify(organizationEmailDomainRepository, never())
                .save(any(OrganizationEmailDomain.class));
    }
}
