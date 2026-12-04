package com.example.agendasaas.service;

import com.example.agendasaas.security.TenantResolver;
import com.example.agendasaas.service.dto.CompanyDTO;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

/**
 * The write-side rules of multi-tenancy that Hibernate's read filter cannot give by itself:
 * the company of a row comes from the token (RF2), and a row can only point at rows of the same company (RF5).
 */
@Component
public class TenantGuard {

    private final TenantResolver tenants;
    private final EntityManager em;

    public TenantGuard(TenantResolver tenants, EntityManager em) {
        this.tenants = tenants;
        this.em = em;
    }

    /** The company for a row being written; refuses a body that names another company, or a token without a tenant. */
    public Long companyFor(CompanyDTO requested) {
        return tenants.companyForWrite(requested == null ? null : requested.getId());
    }

    /** A reference to the company, enough to set the relation without loading it. */
    public com.example.agendasaas.domain.Company companyReference(Long id) {
        return id == null ? null : em.getReference(com.example.agendasaas.domain.Company.class, id);
    }

    /**
     * Fails with 400 unless the referenced row exists for the current tenant. The lookup goes through Hibernate, so
     * rows of other companies do not exist as far as it is concerned. A missing reference is not checked here: the
     * schema decides whether it is optional.
     */
    public void requireOwn(Class<?> type, Long id, String entityName, String field) {
        if (id != null && em.find(type, id) == null) {
            throw new UnknownReferenceException(entityName, field);
        }
    }
}
