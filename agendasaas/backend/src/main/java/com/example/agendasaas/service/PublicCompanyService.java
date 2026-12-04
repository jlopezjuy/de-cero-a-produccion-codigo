package com.example.agendasaas.service;

import com.example.agendasaas.repository.CompanyRepository;
import com.example.agendasaas.service.dto.PublicCompanyDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The public face of a company, for the welcome screen of the app. */
@Service
@Transactional(readOnly = true)
public class PublicCompanyService {

    private final CompanyRepository companies;

    public PublicCompanyService(CompanyRepository companies) {
        this.companies = companies;
    }

    public PublicCompanyDTO bySlug(String slug) {
        return companies
            .findBySlugAndActiveTrue(slug)
            .map(CustomerPortalService.PublicCompanyMapper::toDto)
            .orElseThrow(() -> new ResourceNotFoundException("Unknown company"));
    }
}
