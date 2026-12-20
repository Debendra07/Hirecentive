package com.hirecentive.organization.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;

import com.hirecentive.organization.service.OrganizationEmailDomainService;
import com.hirecentive.organization.entity.OrganizationEmailDomain;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class OrganizationDomainVerificationScheduler {

    private final int batchSize;

    private final OrganizationEmailDomainService organizationEmailDomainService;

    private static final Logger logger =
            LoggerFactory.getLogger(OrganizationDomainVerificationScheduler.class);

    public OrganizationDomainVerificationScheduler(
            OrganizationEmailDomainService organizationEmailDomainService,
            @Value("${hirecentive.verification.scheduler.batch-size}") int batchSize
    ) {
        this.organizationEmailDomainService = organizationEmailDomainService;
        this.batchSize = batchSize;
    }

    @Scheduled(
            fixedDelayString = "${hirecentive.verification.scheduler.fixed-delay}"
    )
    public void verifyPendingDomains() {

        logger.info("Starting scheduled organization domain verification...");

        Page<OrganizationEmailDomain> pendingDomains =
                organizationEmailDomainService.getPendingDomains(batchSize);

        for (OrganizationEmailDomain domain : pendingDomains.getContent()) {

            try {

                boolean verified =
                        organizationEmailDomainService.verifyDomainAutomatically(
                                domain.getId()
                        );

                logger.info(
                        "Domain: {} | Verified: {}",
                        domain.getDomain(),
                        verified
                );

            } catch (RuntimeException exception) {

                logger.error(
                        "Failed to verify organization email domain ID: {}",
                        domain.getId(),
                        exception
                );
            }
        }
    }
}