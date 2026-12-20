package com.hirecentive.organization.scheduler;

import com.hirecentive.organization.entity.OrganizationEmailDomain;
import com.hirecentive.organization.service.OrganizationEmailDomainService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationDomainVerificationSchedulerTest {

    @Mock
    private OrganizationEmailDomainService organizationEmailDomainService;

    @Mock
    private OrganizationEmailDomain domain;

    private OrganizationDomainVerificationScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new OrganizationDomainVerificationScheduler(
                organizationEmailDomainService,
                50
        );
    }

    @Test
    void verifyPendingDomains_shouldVerifyPendingDomainSuccessfully() {

        // Arrange
        when(domain.getId()).thenReturn(1L);
        when(domain.getDomain()).thenReturn("giet.edu");

        when(organizationEmailDomainService.getPendingDomains(50))
                .thenReturn(new PageImpl<>(List.of(domain)));

        when(organizationEmailDomainService.verifyDomainAutomatically(1L))
                .thenReturn(true);

        // Act
        scheduler.verifyPendingDomains();

        // Assert
        verify(organizationEmailDomainService).getPendingDomains(50);

        verify(organizationEmailDomainService)
                .verifyDomainAutomatically(1L);
    }

    @Test
    void verifyPendingDomains_shouldContinueWhenOneDomainFails() {

        // Arrange
        OrganizationEmailDomain firstDomain = mock(OrganizationEmailDomain.class);
        OrganizationEmailDomain secondDomain = mock(OrganizationEmailDomain.class);

        when(firstDomain.getId()).thenReturn(1L);


        when(secondDomain.getId()).thenReturn(2L);
        when(secondDomain.getDomain()).thenReturn("rgit.edu");

        when(organizationEmailDomainService.getPendingDomains(50))
                .thenReturn(new PageImpl<>(List.of(firstDomain, secondDomain)));

        when(organizationEmailDomainService.verifyDomainAutomatically(1L))
                .thenThrow(new IllegalStateException("DNS verification failed"));

        when(organizationEmailDomainService.verifyDomainAutomatically(2L))
                .thenReturn(true);

        // Act
        scheduler.verifyPendingDomains();

        // Assert
        verify(organizationEmailDomainService).verifyDomainAutomatically(1L);

        verify(organizationEmailDomainService).verifyDomainAutomatically(2L);
    }

    @Test
    void verifyPendingDomains_shouldHandleEmptyBatch() {

        // Arrange
        when(organizationEmailDomainService.getPendingDomains(50))
                .thenReturn(new PageImpl<>(List.of()));

        // Act
        scheduler.verifyPendingDomains();

        // Assert
        verify(organizationEmailDomainService).getPendingDomains(50);

        verify(organizationEmailDomainService, never())
                .verifyDomainAutomatically(anyLong());
    }

    @Test
    void verifyPendingDomains_shouldUseConfiguredBatchSize() {

        // Arrange
        OrganizationDomainVerificationScheduler customScheduler =
                new OrganizationDomainVerificationScheduler(
                        organizationEmailDomainService,
                        25
                );

        when(organizationEmailDomainService.getPendingDomains(25))
                .thenReturn(new PageImpl<>(List.of()));

        // Act
        customScheduler.verifyPendingDomains();

        // Assert
        verify(organizationEmailDomainService)
                .getPendingDomains(25);
    }
}