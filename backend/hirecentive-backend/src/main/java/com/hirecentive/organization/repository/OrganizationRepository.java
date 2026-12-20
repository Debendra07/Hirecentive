package com.hirecentive.organization.repository;

import com.hirecentive.organization.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrganizationRepository
        extends JpaRepository<Organization, Long>{

    Optional<Organization> findByCode(String code);

    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, Long id);
}