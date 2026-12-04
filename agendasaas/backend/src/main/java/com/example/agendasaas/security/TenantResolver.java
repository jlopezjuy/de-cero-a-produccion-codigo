package com.example.agendasaas.security;

import java.util.Map;
import org.hibernate.cfg.MultiTenancySettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Resolves the current company (tenant) for every Hibernate session.
 *
 * The tenant comes only from the signed JWT claim {@value #TENANT_CLAIM}, never from the request body.
 * Without that claim the session gets {@link #NO_TENANT}, an id that matches no row: access fails closed.
 * {@link #ROOT} (no filtering) is only used when {@code application.tenancy.unauthenticated-is-root} is true,
 * which the test configuration enables so generated tests can run without a token.
 */
@Component
public class TenantResolver implements CurrentTenantIdentifierResolver<Long>, HibernatePropertiesCustomizer {

    public static final String TENANT_CLAIM = "tenant";
    public static final Long NO_TENANT = -1L;
    public static final Long ROOT = 0L;

    private final boolean unauthenticatedIsRoot;

    public TenantResolver(@Value("${application.tenancy.unauthenticated-is-root:false}") boolean unauthenticatedIsRoot) {
        this.unauthenticatedIsRoot = unauthenticatedIsRoot;
    }

    @Override
    public Long resolveCurrentTenantIdentifier() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt) {
            Object claim = jwt.getToken().getClaims().get(TENANT_CLAIM);
            return claim instanceof Number n ? n.longValue() : NO_TENANT;
        }
        return unauthenticatedIsRoot ? ROOT : NO_TENANT;
    }

    @Override
    public boolean isRoot(Long tenantId) {
        return ROOT.equals(tenantId);
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }

    /**
     * Rejects a write whose company differs from the current tenant. The root tenant may write any company.
     */
    public void checkWriteAllowed(Long companyId) {
        Long current = resolveCurrentTenantIdentifier();
        if (!isRoot(current) && (companyId == null || !companyId.equals(current))) {
            throw new com.example.agendasaas.security.TenantMismatchException();
        }
    }

    /**
     * The company a new or changed row must belong to. It is the tenant of the token: a body that names another
     * company is refused, and so is a token without a tenant. The root tenant (tests only) may choose the company.
     */
    public Long companyForWrite(Long requested) {
        Long current = resolveCurrentTenantIdentifier();
        if (isRoot(current)) {
            return requested;
        }
        if (NO_TENANT.equals(current) || (requested != null && !requested.equals(current))) {
            throw new TenantMismatchException();
        }
        return current;
    }

    @Override
    public void customize(Map<String, Object> hibernateProperties) {
        hibernateProperties.put(MultiTenancySettings.MULTI_TENANT_IDENTIFIER_RESOLVER, this);
    }
}
