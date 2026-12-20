
package com.hirecentive.organization.repository;

import com.hirecentive.organization.entity.OrganizationEmailDomain;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.hirecentive.organization.entity.OrganizationDomainVerificationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;

import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

public interface OrganizationEmailDomainRepository
        extends JpaRepository<OrganizationEmailDomain, Long> {

    boolean existsByDomainIgnoreCase(String domain);

    Optional<OrganizationEmailDomain> findByDomainIgnoreCase(String domain);

    @EntityGraph(attributePaths = {"organization"})
    List<OrganizationEmailDomain> findAllByOrganizationId(Long organizationId);

    List<OrganizationEmailDomain> findAllByVerificationStatus(
            OrganizationDomainVerificationStatus verificationStatus
    );

    List<OrganizationEmailDomain> findAllByOrganizationIdAndVerificationStatus(
            Long organizationId,
            OrganizationDomainVerificationStatus verificationStatus
    );

    Page<OrganizationEmailDomain> findByVerificationStatus(
            OrganizationDomainVerificationStatus verificationStatus,
            Pageable pageable
    );
}
