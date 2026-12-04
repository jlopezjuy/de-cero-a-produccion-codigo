package com.example.agendasaas.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.agendasaas.security.TenantMismatchException;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class TenantResolverTest {

    private final TenantResolver productionResolver = new TenantResolver(false);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usesTenantClaimFromJwt() {
        authenticateWithJwt(42L);
        assertThat(productionResolver.resolveCurrentTenantIdentifier()).isEqualTo(42L);
    }

    @Test
    void jwtWithoutTenantClaimGetsNoTenant() {
        authenticateWithJwt(null);
        assertThat(productionResolver.resolveCurrentTenantIdentifier()).isEqualTo(TenantResolver.NO_TENANT);
    }

    @Test
    void nonJwtAuthenticationGetsNoTenantOutsideTests() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("user", "x"));
        assertThat(productionResolver.resolveCurrentTenantIdentifier()).isEqualTo(TenantResolver.NO_TENANT);
        assertThat(productionResolver.isRoot(TenantResolver.NO_TENANT)).isFalse();
    }

    @Test
    void writeForAnotherCompanyIsRejected() {
        authenticateWithJwt(42L);
        assertThatThrownBy(() -> productionResolver.checkWriteAllowed(7L)).isInstanceOf(TenantMismatchException.class);
        productionResolver.checkWriteAllowed(42L);
    }

    private static void authenticateWithJwt(Long tenant) {
        Jwt.Builder jwt = Jwt.withTokenValue("t").header("alg", "HS512").subject("user").issuedAt(Instant.now());
        if (tenant != null) {
            jwt.claim(TenantResolver.TENANT_CLAIM, tenant);
        }
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt.build()));
    }
}
