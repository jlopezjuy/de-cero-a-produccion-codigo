package com.example.agendasaas.service;

import com.example.agendasaas.domain.Company;
import com.example.agendasaas.repository.CompanyRepository;
import com.example.agendasaas.security.TenantMismatchException;
import com.example.agendasaas.security.TenantResolver;
import com.example.agendasaas.service.dto.BrandRequest;
import com.example.agendasaas.service.dto.MyCompanyDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The company of the signed-in user. Which one is never asked: it is the tenant of the token (RF2).
 */
@Service
@Transactional
public class MyCompanyService {

    private final CompanyRepository companies;
    private final TenantResolver tenants;

    public MyCompanyService(CompanyRepository companies, TenantResolver tenants) {
        this.companies = companies;
        this.tenants = tenants;
    }

    @Transactional(readOnly = true)
    public MyCompanyDTO get() {
        return toDto(current());
    }

    public MyCompanyDTO updateBrand(BrandRequest request) {
        BrandRules.validate(request.brandColor(), request.radiusPx());
        Company company = current();
        company.setBrandColor(request.brandColor() == null ? null : request.brandColor().toUpperCase());
        company.setRadiusPx(request.radiusPx());
        return toDto(companies.save(company));
    }

    private Company current() {
        Long id = tenants.resolveCurrentTenantIdentifier();
        if (id == null || id <= 0) {
            throw new TenantMismatchException();
        }
        return companies.findById(id).orElseThrow(TenantMismatchException::new);
    }

    private static MyCompanyDTO toDto(Company c) {
        return new MyCompanyDTO(
            c.getId(),
            c.getName(),
            c.getSlug(),
            c.getTimezone(),
            c.getBrandColor() == null ? BrandRules.DEFAULT_COLOR : c.getBrandColor(),
            c.getRadiusPx() == null ? BrandRules.DEFAULT_RADIUS : c.getRadiusPx()
        );
    }
}
