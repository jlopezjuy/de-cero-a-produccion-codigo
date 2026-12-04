package com.example.agendasaas.repository;

import com.example.agendasaas.domain.Company;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Company entity.
 */
@SuppressWarnings("unused")
@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {
    java.util.Optional<Company> findBySlugAndActiveTrue(String slug);
}
