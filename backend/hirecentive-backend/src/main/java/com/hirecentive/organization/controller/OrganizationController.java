package com.hirecentive.organization.controller;

import com.hirecentive.organization.dto.request.CreateOrganizationRequest;
import com.hirecentive.organization.dto.request.UpdateOrganizationRequest;
import com.hirecentive.organization.dto.request.UpdateOrganizationStatusRequest;
import com.hirecentive.organization.dto.response.OrganizationResponse;
import com.hirecentive.organization.service.OrganizationService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    // Constructor Injection
    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    // CREATE ORGANIZATION
    @PostMapping
    public ResponseEntity<OrganizationResponse> createOrganization(
            @Valid @RequestBody CreateOrganizationRequest request
    ) {
        OrganizationResponse response =
                organizationService.createOrganization(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // GET ORGANIZATION BY ID
    @GetMapping("/{id}")
    public ResponseEntity<OrganizationResponse> getOrganizationById(
            @PathVariable Long id
    ) {
        OrganizationResponse response =
                organizationService.getOrganizationById(id);

        return ResponseEntity.ok(response);
    }

    // GET ORGANIZATION BY CODE
    @GetMapping("/code/{code}")
    public ResponseEntity<OrganizationResponse> getOrganizationByCode(
            @PathVariable String code
    ) {
        return ResponseEntity.ok(
                organizationService.getOrganizationByCode(code)
        );
    }

    // GET ALL ORGANIZATIONS (PAGINATED)
    @GetMapping
    public ResponseEntity<Page<OrganizationResponse>> getAllOrganizations(
            @PageableDefault(
                    size = 10,
                    sort = "name",
                    direction = Sort.Direction.ASC
            ) Pageable pageable
    ) {
        Page<OrganizationResponse> response =
                organizationService.getAllOrganizations(pageable);

        return ResponseEntity.ok(response);
    }

    // UPDATE ORGANIZATION
    @PutMapping("/{id}")
    public ResponseEntity<OrganizationResponse> updateOrganization(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrganizationRequest request
    ) {
        OrganizationResponse response =
                organizationService.updateOrganization(id, request);

        return ResponseEntity.ok(response);
    }

    // UPDATE ORGANIZATION STATUS
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrganizationResponse> updateOrganizationStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrganizationStatusRequest request
    ) {
        OrganizationResponse response =
                organizationService.updateOrganizationStatus(id, request);

        return ResponseEntity.ok(response);
    }
}
