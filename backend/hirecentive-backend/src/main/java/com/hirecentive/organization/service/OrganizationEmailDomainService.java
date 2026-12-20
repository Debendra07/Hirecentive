
package com.hirecentive.organization.service;

import com.hirecentive.organization.dto.response.AddOrganizationEmailDomainResponse;
import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationEmailDomain;
import com.hirecentive.organization.entity.OrganizationDomainVerificationStatus;
import com.hirecentive.organization.exception.DuplicateOrganizationEmailDomainException;
import com.hirecentive.organization.exception.OrganizationEmailDomainNotFoundException;
import com.hirecentive.organization.exception.OrganizationNotFoundException;
import com.hirecentive.organization.policy.OrganizationAccessPolicy;
import com.hirecentive.organization.repository.OrganizationEmailDomainRepository;
import com.hirecentive.organization.repository.OrganizationRepository;
import com.hirecentive.user.entity.User;
import com.hirecentive.user.service.CurrentUserService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@Service
public class OrganizationEmailDomainService {

    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
            "^(?=.{1,253}$)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$"
    );

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final String DNS_RECORD_PREFIX =
            "hirecentive-verification=";

    private final OrganizationEmailDomainRepository organizationEmailDomainRepository;
    private final OrganizationRepository organizationRepository;
    private final DnsVerificationService dnsVerificationService;
    private final CurrentUserService currentUserService;
    private final OrganizationAccessPolicy organizationAccessPolicy;

    // Constructor injection.
    public OrganizationEmailDomainService(
            OrganizationEmailDomainRepository organizationEmailDomainRepository,
            OrganizationRepository organizationRepository,
            DnsVerificationService dnsVerificationService,
            CurrentUserService currentUserService,
            OrganizationAccessPolicy organizationAccessPolicy
    ) {
        this.organizationEmailDomainRepository = organizationEmailDomainRepository;
        this.organizationRepository = organizationRepository;
        this.dnsVerificationService = dnsVerificationService;
        this.currentUserService = currentUserService;
        this.organizationAccessPolicy = organizationAccessPolicy;
    }

    public Page<OrganizationEmailDomain> getPendingDomains(int batchSize) {

        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "Batch size must be greater than zero."
            );
        }

        Pageable pageable = PageRequest.of(
                0,
                batchSize,
                Sort.by(
                        Sort.Order.asc("lastVerificationAttemptAt").nullsFirst(),
                        Sort.Order.asc("id")
                )
        );

        return organizationEmailDomainRepository.findByVerificationStatus(
                OrganizationDomainVerificationStatus.PENDING,
                pageable
        );
    }

    // Normalize domain.
    private String normalizeDomain(String domain) {

        if (domain == null) {
            throw new IllegalArgumentException("Domain cannot be null.");
        }

        return domain.trim().toLowerCase(Locale.ROOT);
    }

    // Validate domain format.
    private void validateDomain(String domain) {

        if (domain == null || !DOMAIN_PATTERN.matcher(domain).matches()) {
            throw new IllegalArgumentException("Invalid email domain.");
        }
    }

    // Check whether domain already exists.
    private void ensureDomainDoesNotExist(String domain) {

        if (organizationEmailDomainRepository.existsByDomainIgnoreCase(domain)) {
            throw new DuplicateOrganizationEmailDomainException(domain);
        }
    }

    // Find organization or throw exception.
    private Organization getOrganizationOrThrow(Long organizationId) {

        return organizationRepository.findById(organizationId)
                .orElseThrow(() -> new OrganizationNotFoundException(organizationId));
    }

    // Find domain or throw exception.
    private OrganizationEmailDomain getDomainOrThrow(Long domainId) {

        return organizationEmailDomainRepository.findById(domainId)
                .orElseThrow(
                        () -> new OrganizationEmailDomainNotFoundException(domainId)
                );
    }

    // Generate secure verification token.
    private String generateVerificationToken() {

        byte[] randomBytes = new byte[32];

        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    // Hash verification token using SHA-256.
    private String hashVerificationToken(String token) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hashedBytes = digest.digest(
                    token.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            return java.util.HexFormat.of().formatHex(hashedBytes);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available.",
                    exception
            );
        }
    }

    // Compare token hashes using constant-time comparison.
    private boolean tokenMatches(String rawToken, String storedHash) {

        if (rawToken == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }

        try {
            byte[] candidateHash = java.util.HexFormat.of().parseHex(
                    hashVerificationToken(rawToken)
            );

            byte[] expectedHash = java.util.HexFormat.of().parseHex(storedHash);

            return MessageDigest.isEqual(candidateHash, expectedHash);

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    // Add a new email domain to an organization.
    @Transactional
    public AddOrganizationEmailDomainResponse addDomain(
            Long organizationId,
            String domain
    ) {

        // Step 1: Verify organization exists.
        Organization organization = getOrganizationOrThrow(organizationId);

        // Step 2: Retrieve authenticated user.
        User currentUser = currentUserService.getCurrentUser();

        // Step 3: Validate organization write access.
        organizationAccessPolicy.validateOrganizationWriteAccess(
                currentUser,
                organization
        );

        // Step 4: Normalize domain.
        String normalizedDomain = normalizeDomain(domain);

        // Step 5: Validate domain format.
        validateDomain(normalizedDomain);

        // Step 6: Check for duplicate domain.
        ensureDomainDoesNotExist(normalizedDomain);

        // Step 7: Generate secure verification token.
        String rawToken = generateVerificationToken();

        // Step 8: Hash verification token.
        String tokenHash = hashVerificationToken(rawToken);

        // Step 9: Create domain entity.
        OrganizationEmailDomain emailDomain = new OrganizationEmailDomain();

        // Step 10: Associate domain with organization.
        emailDomain.setOrganization(organization);

        // Step 11: Set normalized domain.
        emailDomain.setDomain(normalizedDomain);

        // Step 12: Set initial verification status.
        emailDomain.setVerificationStatus(
                OrganizationDomainVerificationStatus.PENDING
        );

        // Step 13: Store only the token hash.
        emailDomain.setVerificationTokenHash(tokenHash);

        // Step 14: Save domain.
        OrganizationEmailDomain savedDomain =
                organizationEmailDomainRepository.save(emailDomain);

        // Step 15: Return response containing raw token.
        return new AddOrganizationEmailDomainResponse(savedDomain, rawToken);
    }

    // Retrieve all domains belonging to an organization.
    @Transactional(readOnly = true)
    public List<OrganizationEmailDomain> getDomainsByOrganization(
            Long organizationId
    ) {

        Organization organization = getOrganizationOrThrow(organizationId);

        User currentUser = currentUserService.getCurrentUser();

        organizationAccessPolicy.validateOrganizationReadAccess(
                currentUser,
                organization
        );

        return organizationEmailDomainRepository
                .findAllByOrganizationId(organizationId);
    }

    // Verify domain ownership using DNS TXT record.

    @Transactional
    public boolean verifyDomainOwnership(
            Long organizationId,
            Long domainId
    ) {

        // Step 1: Find domain.
        OrganizationEmailDomain emailDomain = getDomainOrThrow(domainId);

        // Step 2: Verify that the domain belongs to the requested organization.
        if (!emailDomain.getOrganization().getId().equals(organizationId)) {
            throw new OrganizationEmailDomainNotFoundException(domainId);
        }

        // Step 3: Retrieve authenticated user.
        User currentUser = currentUserService.getCurrentUser();

        // Step 4: Validate write access to the owning organization.
        organizationAccessPolicy.validateOrganizationWriteAccess(
                currentUser,
                emailDomain.getOrganization()
        );

        // Step 5: Perform shared DNS verification.
        return performDnsVerification(emailDomain);
    }


    private boolean performDnsVerification(OrganizationEmailDomain emailDomain) {

        // Step 1: Already verified? No need to verify again.
        if (emailDomain.getVerificationStatus()
                == OrganizationDomainVerificationStatus.VERIFIED) {
            return true;
        }

        // Step 2: Record verification attempt.
        emailDomain.setVerificationAttempts(
                emailDomain.getVerificationAttempts() + 1
        );

        emailDomain.setLastVerificationAttemptAt(Instant.now());

        // Step 3: Get stored token hash.
        String storedHash = emailDomain.getVerificationTokenHash();

        if (storedHash == null || storedHash.isBlank()) {
            organizationEmailDomainRepository.save(emailDomain);
            return false;
        }

        // Step 4: Construct DNS TXT record name.
        String recordName =
                "_hirecentive-verification." + emailDomain.getDomain();

        // Step 5: Retrieve TXT records.
        List<String> txtRecords;

        try {
            txtRecords = dnsVerificationService.lookupTxtRecords(recordName);

        } catch (IllegalStateException exception) {
            organizationEmailDomainRepository.save(emailDomain);
            return false;
        }

        // Step 6: Search for matching verification token.
        boolean verified = false;

        for (String record : txtRecords) {

            if (record == null) {
                continue;
            }

            String normalizedRecord = record.trim();

            if (normalizedRecord.startsWith("\"")
                    && normalizedRecord.endsWith("\"")
                    && normalizedRecord.length() >= 2) {

                normalizedRecord = normalizedRecord.substring(
                        1,
                        normalizedRecord.length() - 1
                );
            }

            if (!normalizedRecord.startsWith(DNS_RECORD_PREFIX)) {
                continue;
            }

            String rawToken = normalizedRecord.substring(
                    DNS_RECORD_PREFIX.length()
            );

            if (tokenMatches(rawToken, storedHash)) {
                verified = true;
                break;
            }
        }

        // Step 7: Update verification status.
        if (verified) {
            emailDomain.setVerificationStatus(
                    OrganizationDomainVerificationStatus.VERIFIED
            );

            emailDomain.setVerifiedAt(Instant.now());
        }

        // Step 8: Save updated domain.
        organizationEmailDomainRepository.save(emailDomain);

        return verified;
    }

    @Transactional
    public boolean verifyDomainAutomatically(Long domainId) {

        OrganizationEmailDomain emailDomain = getDomainOrThrow(domainId);

        if (emailDomain.getVerificationStatus()
                != OrganizationDomainVerificationStatus.PENDING) {
            return false;
        }

        return performDnsVerification(emailDomain);
    }
}
