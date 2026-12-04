package com.example.agendasaas.service;

import com.example.agendasaas.repository.CompanyRepository;
import com.example.agendasaas.security.TenantResolver;
import com.example.agendasaas.service.dto.SignupRequest;
import org.springframework.stereotype.Service;

/**
 * Public sign-up of a customer in a company chosen by its slug. There is no token yet, so the company is the only
 * tenant this request can have; it is resolved here from the slug and never from the body. This class is not
 * transactional on purpose: the transaction must start inside {@link TenantResolver#runAs}.
 */
@Service
public class CustomerSignupService {

    private final CompanyRepository companies;
    private final TenantResolver tenants;
    private final CustomerAccountCreator accounts;

    public CustomerSignupService(CompanyRepository companies, TenantResolver tenants, CustomerAccountCreator accounts) {
        this.companies = companies;
        this.tenants = tenants;
        this.accounts = accounts;
    }

    public void signUp(String slug, SignupRequest request) {
        Long companyId = companies.findBySlugAndActiveTrue(slug).orElseThrow(() -> new ResourceNotFoundException("Unknown company")).getId();
        tenants.runAs(
            companyId,
            () -> {
                accounts.create(companyId, request);
                return null;
            }
        );
    }
}
