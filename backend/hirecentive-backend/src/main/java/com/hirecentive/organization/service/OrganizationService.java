
package com.hirecentive.organization.service;

import com.hirecentive.organization.dto.request.CreateOrganizationRequest;
import com.hirecentive.organization.dto.request.UpdateOrganizationRequest;
import com.hirecentive.organization.dto.request.UpdateOrganizationStatusRequest;
import com.hirecentive.organization.dto.response.OrganizationResponse;

import com.hirecentive.organization.entity.Organization;

import com.hirecentive.organization.exception.DuplicateOrganizationCodeException;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import com.hirecentive.organization.exception.OrganizationNotFoundException;

import com.hirecentive.organization.repository.OrganizationRepository;
import com.hirecentive.organization.policy.OrganizationAccessPolicy;

import com.hirecentive.user.entity.User;
import com.hirecentive.user.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;

@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationAccessPolicy organizationAccessPolicy;
    private final UserRepository userRepository;

    public OrganizationService(
            OrganizationRepository organizationRepository,
            OrganizationAccessPolicy organizationAccessPolicy,
            UserRepository userRepository
    ) {
        this.organizationRepository = organizationRepository;
        this.organizationAccessPolicy = organizationAccessPolicy;
        this.userRepository = userRepository;
    }

    // Retrieve the currently authenticated user
    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                ||  authentication instanceof AnonymousAuthenticationToken
                || authentication.getName() == null) {

            throw new OrganizationAccessDeniedException(
                    "Authenticated user information is unavailable."
            );
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new OrganizationAccessDeniedException(
                                "Authenticated user account was not found."
                        )
                );
    }

    // Get organization by code
    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public OrganizationResponse getOrganizationByCode(String code) {

        Organization organization = organizationRepository.findByCode(code)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(code)
                );

        User currentUser = getCurrentUser();

        organizationAccessPolicy.validateOrganizationReadAccess(
                currentUser,
                organization
        );

        return OrganizationResponse.from(organization);
    }

    // Create organization
    @Transactional
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public OrganizationResponse createOrganization(
            CreateOrganizationRequest request
    ) {

        if (organizationRepository.existsByCode(request.getCode())) {
            throw new DuplicateOrganizationCodeException(request.getCode());
        }

        Organization organization = new Organization();

        organization.setName(request.getName());
        organization.setCode(request.getCode());

        Organization savedOrganization =
                organizationRepository.save(organization);

        return OrganizationResponse.from(savedOrganization);
    }

    // Update complete organization details
    @Transactional
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public OrganizationResponse updateOrganization(
            Long id,
            UpdateOrganizationRequest request
    ) {

        // 1. Find organization
        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(id)
                );

        // 2. Validate write access
        organizationAccessPolicy.validateWriteAccess(
                organization.getStatus()
        );

        // 3. Check duplicate organization code
        if (organizationRepository.existsByCodeAndIdNot(
                request.getCode(), id
        )) {
            throw new DuplicateOrganizationCodeException(
                    request.getCode()
            );
        }

        // 4. Update organization details
        organization.setName(request.getName());
        organization.setCode(request.getCode());

        // 5. Save updated organization
        Organization updatedOrganization =
                organizationRepository.save(organization);

        // 6. Return response DTO
        return OrganizationResponse.from(updatedOrganization);
    }

    // Update organization status only
    @Transactional
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public OrganizationResponse updateOrganizationStatus(
            Long id,
            UpdateOrganizationStatusRequest request
    ) {

        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(id)
                );

        organization.setStatus(request.getStatus());

        Organization updatedOrganization =
                organizationRepository.save(organization);

        return OrganizationResponse.from(updatedOrganization);
    }

    // Get organization by ID
    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public OrganizationResponse getOrganizationById(Long id) {

        // 1. Find organization
        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(id)
                );

        // 2. Get authenticated user
        User currentUser = getCurrentUser();

        // 3. Validate tenant ownership and organization status
        organizationAccessPolicy.validateOrganizationReadAccess(
                currentUser,
                organization
        );

        // 4. Return response
        return OrganizationResponse.from(organization);
    }

    // Get all organizations with pagination
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Page<OrganizationResponse> getAllOrganizations(
            Pageable pageable
    ) {

        return organizationRepository.findAll(pageable)
                .map(OrganizationResponse::from);
    }
}
