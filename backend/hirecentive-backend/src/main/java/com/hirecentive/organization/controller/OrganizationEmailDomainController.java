
package com.hirecentive.organization.controller;

import com.hirecentive.organization.dto.request.AddOrganizationEmailDomainRequest;
import com.hirecentive.organization.dto.response.AddOrganizationEmailDomainResponse;
import com.hirecentive.organization.dto.response.OrganizationEmailDomainResponse;
import com.hirecentive.organization.service.OrganizationEmailDomainService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class OrganizationEmailDomainController {

    private final OrganizationEmailDomainService organizationEmailDomainService;

    public OrganizationEmailDomainController(
            OrganizationEmailDomainService organizationEmailDomainService
    ) {
        this.organizationEmailDomainService = organizationEmailDomainService;
    }

    // Add a new email domain to an organization.
    @PostMapping("/organizations/{organizationId}/domains")
    public ResponseEntity<AddOrganizationEmailDomainResponse> addDomain(
            @PathVariable Long organizationId,
            @Valid @RequestBody AddOrganizationEmailDomainRequest request
    ) {

        AddOrganizationEmailDomainResponse response =
                organizationEmailDomainService.addDomain(
                        organizationId,
                        request.getDomain()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Retrieve all email domains belonging to an organization.
    @GetMapping("/organizations/{organizationId}/domains")
    public ResponseEntity<List<OrganizationEmailDomainResponse>> getDomainsByOrganization(
            @PathVariable Long organizationId
    ) {

        List<OrganizationEmailDomainResponse> response =
                organizationEmailDomainService
                        .getDomainsByOrganization(organizationId)
                        .stream()
                        .map(OrganizationEmailDomainResponse::from)
                        .toList();

        return ResponseEntity.ok(response);
    }

    // Manually verify organization domain ownership using DNS TXT.
    @PostMapping("/organizations/{organizationId}/domains/{domainId}/verify")
    public ResponseEntity<Boolean> verifyDomainOwnership(
            @PathVariable Long organizationId,
            @PathVariable Long domainId
    ) {

        boolean verified =
                organizationEmailDomainService.verifyDomainOwnership(
                        organizationId,
                        domainId
                );

        return ResponseEntity.ok(verified);
    }
}
