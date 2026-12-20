
package com.hirecentive.organization.service;

import com.hirecentive.organization.dto.request.CreateOrganizationRequest;
import com.hirecentive.organization.dto.request.UpdateOrganizationRequest;
import com.hirecentive.organization.dto.response.OrganizationResponse;
import com.hirecentive.organization.entity.Organization;
import com.hirecentive.organization.entity.OrganizationStatus;
import com.hirecentive.organization.exception.DuplicateOrganizationCodeException;
import com.hirecentive.organization.exception.OrganizationAccessDeniedException;
import com.hirecentive.organization.exception.OrganizationNotFoundException;
import com.hirecentive.organization.policy.OrganizationAccessPolicy;
import com.hirecentive.organization.repository.OrganizationRepository;
import com.hirecentive.user.entity.User;
import com.hirecentive.user.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceTest {

    private static final String TEST_EMAIL = "admin@example.com";

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationAccessPolicy organizationAccessPolicy;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OrganizationService organizationService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // Helper: establish an authenticated test user
    private User authenticateAsTestUser() {

        User currentUser = mock(User.class);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        TEST_EMAIL,
                        "password",
                        List.of()
                )
        );

        when(userRepository.findByEmail(TEST_EMAIL))
                .thenReturn(Optional.of(currentUser));

        return currentUser;
    }

    // Helper: create an organization fixture
    private Organization createOrganization(
            String name,
            String code,
            OrganizationStatus status
    ) {
        Organization organization = new Organization();

        organization.setName(name);
        organization.setCode(code);
        organization.setStatus(status);

        return organization;
    }

    // TEST 1: Successful organization creation
    @Test
    void shouldCreateOrganizationSuccessfully() {

        CreateOrganizationRequest request = new CreateOrganizationRequest();
        request.setName("GIET University");
        request.setCode("GIET");

        when(organizationRepository.existsByCode("GIET"))
                .thenReturn(false);

        when(organizationRepository.save(any(Organization.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrganizationResponse response =
                organizationService.createOrganization(request);

        assertNotNull(response);
        assertEquals("GIET University", response.getName());
        assertEquals("GIET", response.getCode());
        assertEquals(OrganizationStatus.ACTIVE, response.getStatus());

        verify(organizationRepository).existsByCode("GIET");
        verify(organizationRepository).save(any(Organization.class));
    }

    // TEST 2: Duplicate organization code during creation
    @Test
    void shouldThrowExceptionWhenOrganizationCodeAlreadyExists() {

        CreateOrganizationRequest request = new CreateOrganizationRequest();
        request.setName("GIET University");
        request.setCode("GIET");

        when(organizationRepository.existsByCode("GIET"))
                .thenReturn(true);

        assertThrows(
                DuplicateOrganizationCodeException.class,
                () -> organizationService.createOrganization(request)
        );

        verify(organizationRepository).existsByCode("GIET");

        verify(organizationRepository, never())
                .save(any(Organization.class));
    }

    // TEST 3: Successful update for ACTIVE organization
    @Test
    void shouldUpdateOrganizationSuccessfully() {

        Long organizationId = 3L;

        UpdateOrganizationRequest request =
                new UpdateOrganizationRequest(
                        "GIET University Updated",
                        "GIET"
                );

        Organization existingOrganization = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.ACTIVE
        );

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(existingOrganization));

        when(organizationRepository.existsByCodeAndIdNot("GIET", organizationId))
                .thenReturn(false);

        when(organizationRepository.save(any(Organization.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrganizationResponse response =
                organizationService.updateOrganization(organizationId, request);

        assertNotNull(response);
        assertEquals("GIET University Updated", response.getName());
        assertEquals("GIET", response.getCode());

        verify(organizationAccessPolicy)
                .validateWriteAccess(OrganizationStatus.ACTIVE);

        ArgumentCaptor<Organization> captor =
                ArgumentCaptor.forClass(Organization.class);

        verify(organizationRepository).save(captor.capture());

        Organization capturedOrganization = captor.getValue();

        assertEquals("GIET University Updated", capturedOrganization.getName());
        assertEquals("GIET", capturedOrganization.getCode());
    }

    // TEST 4: Duplicate organization code during update
    @Test
    void shouldThrowExceptionWhenUpdatingWithDuplicateCode() {

        Long organizationId = 3L;

        UpdateOrganizationRequest request =
                new UpdateOrganizationRequest(
                        "GIET University Updated",
                        "RGIT"
                );

        Organization existingOrganization = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.ACTIVE
        );

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(existingOrganization));

        when(organizationRepository.existsByCodeAndIdNot("RGIT", organizationId))
                .thenReturn(true);

        assertThrows(
                DuplicateOrganizationCodeException.class,
                () -> organizationService.updateOrganization(organizationId, request)
        );

        verify(organizationRepository, never())
                .save(any(Organization.class));
    }

    // TEST 5: Organization not found during update
    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingOrganization() {

        Long organizationId = 99999L;

        UpdateOrganizationRequest request =
                new UpdateOrganizationRequest(
                        "New Organization",
                        "NEW"
                );

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationNotFoundException.class,
                () -> organizationService.updateOrganization(organizationId, request)
        );

        verify(organizationRepository, never())
                .save(any(Organization.class));

        verify(organizationRepository, never())
                .existsByCodeAndIdNot(anyString(), anyLong());
    }

    // TEST 6: INACTIVE organization blocked from update
    @Test
    void shouldThrowExceptionWhenUpdatingInactiveOrganization() {

        Long organizationId = 3L;

        UpdateOrganizationRequest request =
                new UpdateOrganizationRequest(
                        "GIET University Updated",
                        "GIET"
                );

        Organization existingOrganization = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.INACTIVE
        );

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(existingOrganization));

        doThrow(new OrganizationAccessDeniedException(
                "Organization is not allowed to perform write operations."
        )).when(organizationAccessPolicy)
                .validateWriteAccess(OrganizationStatus.INACTIVE);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.updateOrganization(organizationId, request)
        );

        verify(organizationAccessPolicy)
                .validateWriteAccess(OrganizationStatus.INACTIVE);

        verify(organizationRepository, never())
                .save(any(Organization.class));
    }

    // TEST 7: SUSPENDED organization blocked from update
    @Test
    void shouldThrowExceptionWhenUpdatingSuspendedOrganization() {

        Long organizationId = 3L;

        UpdateOrganizationRequest request =
                new UpdateOrganizationRequest(
                        "GIET University Updated",
                        "GIET"
                );

        Organization existingOrganization = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.SUSPENDED
        );

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(existingOrganization));

        doThrow(new OrganizationAccessDeniedException(
                "Organization is not allowed to perform write operations."
        )).when(organizationAccessPolicy)
                .validateWriteAccess(OrganizationStatus.SUSPENDED);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.updateOrganization(organizationId, request)
        );

        verify(organizationAccessPolicy)
                .validateWriteAccess(OrganizationStatus.SUSPENDED);

        verify(organizationRepository, never())
                .save(any(Organization.class));
    }

    // TEST 8: Successfully get organization by ID
    @Test
    void shouldGetOrganizationByIdSuccessfully() {

        Long organizationId = 3L;

        Organization organization = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.ACTIVE
        );

        User currentUser = authenticateAsTestUser();

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(organization));

        OrganizationResponse response =
                organizationService.getOrganizationById(organizationId);

        assertNotNull(response);
        assertEquals("GIET University", response.getName());
        assertEquals("GIET", response.getCode());
        assertEquals(OrganizationStatus.ACTIVE, response.getStatus());

        verify(organizationAccessPolicy)
                .validateOrganizationReadAccess(currentUser, organization);
    }

    // TEST 9: Suspended organization blocked when reading by ID
    @Test
    void shouldThrowExceptionWhenReadingSuspendedOrganization() {

        Long organizationId = 3L;

        Organization organization = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.SUSPENDED
        );

        User currentUser = authenticateAsTestUser();

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(organization));

        doThrow(new OrganizationAccessDeniedException(
                "Organization is not allowed to access existing records."
        )).when(organizationAccessPolicy)
                .validateOrganizationReadAccess(currentUser, organization);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.getOrganizationById(organizationId)
        );

        verify(organizationAccessPolicy)
                .validateOrganizationReadAccess(currentUser, organization);

        verify(organizationRepository, never())
                .save(any(Organization.class));
    }

    // TEST 10: Successfully get organization by code
    @Test
    void shouldGetOrganizationByCodeSuccessfully() {

        String organizationCode = "GIET";

        Organization organization = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.ACTIVE
        );

        User currentUser = authenticateAsTestUser();

        when(organizationRepository.findByCode(organizationCode))
                .thenReturn(Optional.of(organization));

        OrganizationResponse response =
                organizationService.getOrganizationByCode(organizationCode);

        assertNotNull(response);
        assertEquals("GIET University", response.getName());
        assertEquals("GIET", response.getCode());
        assertEquals(OrganizationStatus.ACTIVE, response.getStatus());

        verify(organizationAccessPolicy)
                .validateOrganizationReadAccess(currentUser, organization);
    }

    // TEST 11: Suspended organization blocked when reading by code
    @Test
    void shouldThrowExceptionWhenReadingSuspendedOrganizationByCode() {

        String organizationCode = "GIET";

        Organization organization = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.SUSPENDED
        );

        User currentUser = authenticateAsTestUser();

        when(organizationRepository.findByCode(organizationCode))
                .thenReturn(Optional.of(organization));

        doThrow(new OrganizationAccessDeniedException(
                "Organization is not allowed to access existing records."
        )).when(organizationAccessPolicy)
                .validateOrganizationReadAccess(currentUser, organization);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> organizationService.getOrganizationByCode(organizationCode)
        );

        verify(organizationAccessPolicy)
                .validateOrganizationReadAccess(currentUser, organization);
    }

    // TEST 12: Organization code does not exist
    @Test
    void shouldThrowExceptionWhenOrganizationCodeDoesNotExist() {

        String organizationCode = "UNKNOWN";

        when(organizationRepository.findByCode(organizationCode))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationNotFoundException.class,
                () -> organizationService.getOrganizationByCode(organizationCode)
        );

        verify(organizationRepository).findByCode(organizationCode);

        verifyNoInteractions(userRepository);
        verifyNoInteractions(organizationAccessPolicy);
    }

    // TEST 13: Successfully get all organizations
    @Test
    void shouldGetAllOrganizationsSuccessfully() {

        Organization organization1 = createOrganization(
                "GIET University",
                "GIET",
                OrganizationStatus.ACTIVE
        );

        Organization organization2 = createOrganization(
                "Example University",
                "EXAMPLE",
                OrganizationStatus.SUSPENDED
        );

        List<Organization> organizations = List.of(
                organization1,
                organization2
        );

        Pageable pageable = PageRequest.of(0, 10);

        Page<Organization> organizationPage =
                new PageImpl<>(organizations, pageable, organizations.size());

        when(organizationRepository.findAll(pageable))
                .thenReturn(organizationPage);

        Page<OrganizationResponse> response =
                organizationService.getAllOrganizations(pageable);

        assertNotNull(response);
        assertEquals(2, response.getTotalElements());
        assertEquals(2, response.getContent().size());

        assertEquals("GIET", response.getContent().get(0).getCode());
        assertEquals("EXAMPLE", response.getContent().get(1).getCode());

        assertEquals(
                OrganizationStatus.ACTIVE,
                response.getContent().get(0).getStatus()
        );

        assertEquals(
                OrganizationStatus.SUSPENDED,
                response.getContent().get(1).getStatus()
        );

        verify(organizationRepository).findAll(pageable);
    }

    // TEST 14: Correct pagination metadata
    @Test
    void shouldReturnCorrectPaginationMetadata() {

        Pageable pageable = PageRequest.of(1, 5);

        List<Organization> organizations = List.of(
                new Organization(),
                new Organization()
        );

        Page<Organization> organizationPage =
                new PageImpl<>(organizations, pageable, 12);

        when(organizationRepository.findAll(pageable))
                .thenReturn(organizationPage);

        Page<OrganizationResponse> response =
                organizationService.getAllOrganizations(pageable);

        assertEquals(1, response.getNumber());
        assertEquals(5, response.getSize());
        assertEquals(2, response.getNumberOfElements());
        assertEquals(12, response.getTotalElements());
        assertEquals(3, response.getTotalPages());
        assertTrue(response.hasNext());
        assertTrue(response.hasPrevious());
    }
}
