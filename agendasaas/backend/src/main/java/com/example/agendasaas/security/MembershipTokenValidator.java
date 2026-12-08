package com.example.agendasaas.security;

import static com.example.agendasaas.security.SecurityUtils.AUTHORITIES_CLAIM;

import com.example.agendasaas.repository.MembershipRepository;
import java.util.Arrays;
import java.util.List;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * A signature only proves who issued the token. The company and role inside it are checked against the database on
 * every request, so removing somebody from a company takes effect at once instead of when the token expires.
 */
@Component
public class MembershipTokenValidator implements OAuth2TokenValidator<Jwt> {

    public static final String ERROR_DESCRIPTION = "The membership in this token is no longer valid";

    private final MembershipRepository membershipRepository;

    public MembershipTokenValidator(MembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        Object claim = token.getClaims().get(TenantResolver.TENANT_CLAIM);
        if (claim == null) {
            // Without a company the token reaches no company data.
            return OAuth2TokenValidatorResult.success();
        }
        if (claim instanceof Number tenant && tenant.longValue() > 0 && isStillMember(token, tenant.longValue())) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", ERROR_DESCRIPTION, null));
    }

    private boolean isStillMember(Jwt token, long companyId) {
        List<String> authorities = Arrays.asList(String.valueOf(token.getClaims().get(AUTHORITIES_CLAIM)).split(" "));
        return membershipRepository
            .findActiveByUserLogin(token.getSubject())
            .stream()
            .anyMatch(m -> m.getCompany().getId() == companyId && authorities.contains("ROLE_" + m.getRole().name()));
    }
}
