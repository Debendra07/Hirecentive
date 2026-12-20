
package com.hirecentive.organization.controller;

import com.hirecentive.common.exception.GlobalExceptionHandler;
import com.hirecentive.organization.dto.response.AddOrganizationEmailDomainResponse;
import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationEmailDomain;
import com.hirecentive.organization.entity.OrganizationDomainVerificationStatus;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import com.hirecentive.organization.exception.OrganizationEmailDomainNotFoundException;
import com.hirecentive.organization.exception.OrganizationNotFoundException;
import com.hirecentive.organization.service.OrganizationEmailDomainService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.http.MediaType.APPLICATION_JSON;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrganizationEmailDomainControllerTest {

    @Mock
    private OrganizationEmailDomainService organizationEmailDomainService;

    @InjectMocks
    private OrganizationEmailDomainController organizationEmailDomainController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(organizationEmailDomainController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ---------------------------------------------------------
    // ADD DOMAIN TESTS
    // ---------------------------------------------------------

    @Test
    void addDomain_shouldReturnCreatedWhenRequestIsValid() throws Exception {

        AddOrganizationEmailDomainResponse response =
                mock(AddOrganizationEmailDomainResponse.class);

        when(organizationEmailDomainService.addDomain(
                eq(1L),
                eq("giet.edu")
        )).thenReturn(response);

        mockMvc.perform(post("/api/v1/organizations/1/domains")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "domain": "giet.edu"
                                }
                                """))
                .andExpect(status().isCreated());

        verify(organizationEmailDomainService)
                .addDomain(1L, "giet.edu");
    }

    @Test
    void addDomain_shouldReturnBadRequestWhenDomainIsBlank() throws Exception {

        mockMvc.perform(post("/api/v1/organizations/1/domains")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "domain": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(organizationEmailDomainService);
    }

    @Test
    void addDomain_shouldReturnBadRequestWhenDomainExceedsMaximumLength()
            throws Exception {

        String longDomain = "a".repeat(151);

        mockMvc.perform(post("/api/v1/organizations/1/domains")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "domain": "%s"
                                }
                                """.formatted(longDomain)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(organizationEmailDomainService);
    }

    @Test
    void addDomain_shouldReturnNotFoundWhenOrganizationDoesNotExist()
            throws Exception {

        when(organizationEmailDomainService.addDomain(
                eq(99L),
                eq("giet.edu")
        )).thenThrow(new OrganizationNotFoundException(99L));

        mockMvc.perform(post("/api/v1/organizations/99/domains")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "domain": "giet.edu"
                                }
                                """))
                .andExpect(status().isNotFound());

        verify(organizationEmailDomainService)
                .addDomain(99L, "giet.edu");
    }

    @Test
    void addDomain_shouldReturnForbiddenWhenOrganizationAccessIsDenied()
            throws Exception {

        when(organizationEmailDomainService.addDomain(
                eq(1L),
                eq("giet.edu")
        )).thenThrow(
                new OrganizationAccessDeniedException(
                        "You do not have permission to modify this organization."
                )
        );

        mockMvc.perform(post("/api/v1/organizations/1/domains")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "domain": "giet.edu"
                                }
                                """))
                .andExpect(status().isForbidden());

        verify(organizationEmailDomainService)
                .addDomain(1L, "giet.edu");
    }

    // ---------------------------------------------------------
    // GET DOMAINS TESTS
    // ---------------------------------------------------------

    @Test
    void getDomainsByOrganization_shouldReturnDomainsSuccessfully()
            throws Exception {

        OrganizationEmailDomain domain = mock(OrganizationEmailDomain.class);
        Organization organization = mock(Organization.class);

        when(domain.getId()).thenReturn(1L);
        when(domain.getOrganization()).thenReturn(organization);
        when(organization.getId()).thenReturn(1L);
        when(domain.getDomain()).thenReturn("giet.edu");

        when(domain.getVerificationStatus())
                .thenReturn(OrganizationDomainVerificationStatus.VERIFIED);

        when(domain.getVerificationAttempts()).thenReturn(2);

        when(domain.getLastVerificationAttemptAt())
                .thenReturn(Instant.parse("2026-12-19T10:00:00Z"));

        when(domain.getVerifiedAt())
                .thenReturn(Instant.parse("2026-12-19T10:00:00Z"));

        when(domain.getCreatedAt())
                .thenReturn(Instant.parse("2026-12-18T10:00:00Z"));

        when(domain.getUpdatedAt())
                .thenReturn(Instant.parse("2026-12-19T10:00:00Z"));

        when(organizationEmailDomainService.getDomainsByOrganization(1L))
                .thenReturn(List.of(domain));

        mockMvc.perform(get("/api/v1/organizations/1/domains"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].organizationId").value(1))
                .andExpect(jsonPath("$[0].domain").value("giet.edu"))
                .andExpect(jsonPath("$[0].verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$[0].verificationAttempts").value(2));

        verify(organizationEmailDomainService)
                .getDomainsByOrganization(1L);
    }

    @Test
    void getDomainsByOrganization_shouldReturnEmptyListWhenNoDomainsExist()
            throws Exception {

        when(organizationEmailDomainService.getDomainsByOrganization(1L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/organizations/1/domains"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(organizationEmailDomainService)
                .getDomainsByOrganization(1L);
    }

    @Test
    void getDomainsByOrganization_shouldReturnNotFoundWhenOrganizationDoesNotExist()
            throws Exception {

        when(organizationEmailDomainService.getDomainsByOrganization(99L))
                .thenThrow(new OrganizationNotFoundException(99L));

        mockMvc.perform(get("/api/v1/organizations/99/domains"))
                .andExpect(status().isNotFound());

        verify(organizationEmailDomainService)
                .getDomainsByOrganization(99L);
    }

    @Test
    void getDomainsByOrganization_shouldReturnForbiddenWhenAccessIsDenied()
            throws Exception {

        when(organizationEmailDomainService.getDomainsByOrganization(1L))
                .thenThrow(
                        new OrganizationAccessDeniedException(
                                "You do not have permission to access this organization."
                        )
                );

        mockMvc.perform(get("/api/v1/organizations/1/domains"))
                .andExpect(status().isForbidden());

        verify(organizationEmailDomainService)
                .getDomainsByOrganization(1L);
    }

    // ---------------------------------------------------------
    // MANUAL DOMAIN VERIFICATION TESTS
    // ---------------------------------------------------------

    @Test
    void verifyDomainOwnership_shouldReturnTrueWhenVerificationSucceeds()
            throws Exception {

        when(organizationEmailDomainService.verifyDomainOwnership(1L, 25L))
                .thenReturn(true);

        mockMvc.perform(post(
                        "/api/v1/organizations/1/domains/25/verify"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(true));

        verify(organizationEmailDomainService)
                .verifyDomainOwnership(1L, 25L);
    }

    @Test
    void verifyDomainOwnership_shouldReturnFalseWhenDnsVerificationFails()
            throws Exception {

        when(organizationEmailDomainService.verifyDomainOwnership(1L, 25L))
                .thenReturn(false);

        mockMvc.perform(post(
                        "/api/v1/organizations/1/domains/25/verify"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(false));

        verify(organizationEmailDomainService)
                .verifyDomainOwnership(1L, 25L);
    }

    @Test
    void verifyDomainOwnership_shouldReturnNotFoundWhenDomainDoesNotExist()
            throws Exception {

        when(organizationEmailDomainService.verifyDomainOwnership(1L, 99L))
                .thenThrow(new OrganizationEmailDomainNotFoundException(99L));

        mockMvc.perform(post(
                        "/api/v1/organizations/1/domains/99/verify"
                ))
                .andExpect(status().isNotFound());

        verify(organizationEmailDomainService)
                .verifyDomainOwnership(1L, 99L);
    }

    @Test
    void verifyDomainOwnership_shouldReturnNotFoundWhenDomainBelongsToDifferentOrganization()
            throws Exception {

        when(organizationEmailDomainService.verifyDomainOwnership(1L, 25L))
                .thenThrow(new OrganizationEmailDomainNotFoundException(25L));

        mockMvc.perform(post(
                        "/api/v1/organizations/1/domains/25/verify"
                ))
                .andExpect(status().isNotFound());

        verify(organizationEmailDomainService)
                .verifyDomainOwnership(1L, 25L);
    }

    @Test
    void verifyDomainOwnership_shouldReturnForbiddenWhenAccessIsDenied()
            throws Exception {

        when(organizationEmailDomainService.verifyDomainOwnership(1L, 25L))
                .thenThrow(
                        new OrganizationAccessDeniedException(
                                "You do not have permission to modify this organization."
                        )
                );

        mockMvc.perform(post(
                        "/api/v1/organizations/1/domains/25/verify"
                ))
                .andExpect(status().isForbidden());

        verify(organizationEmailDomainService)
                .verifyDomainOwnership(1L, 25L);
    }
}
