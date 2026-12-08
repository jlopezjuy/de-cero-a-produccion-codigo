package com.example.dentalturnos.security;

import com.example.dentalturnos.domain.Authority;
import com.example.dentalturnos.domain.User;
import com.example.dentalturnos.repository.UserRepository;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * A signed token only says what was true when it was issued. This checks that it is still true: the account exists,
 * is the same one (a login can be deleted and created again), is active and keeps every role the token claims. The user comes from the same cache the application already
 * clears when it changes an account; a change made by hand in the database is seen when that cache expires.
 */
@Component
public class ActiveAccountValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2TokenValidatorResult REVOKED = OAuth2TokenValidatorResult.failure(
        new OAuth2Error("invalid_token", "The account of this session changed", null)
    );

    private final UserRepository userRepository;

    public ActiveAccountValidator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        var user = userRepository.findOneWithAuthoritiesByLogin(token.getSubject()).filter(User::isActivated);
        if (user.isEmpty()) {
            return REVOKED;
        }
        Number claimedId = token.getClaim(SecurityUtils.USER_ID_CLAIM);
        if (claimedId != null && claimedId.longValue() != user.orElseThrow().getId()) {
            return REVOKED;
        }
        var current = user.orElseThrow().getAuthorities().stream().map(Authority::getName).collect(Collectors.toSet());
        var claimed = token.getClaimAsString(SecurityUtils.AUTHORITIES_CLAIM);
        // Only roles live in the database; Spring Security adds other entries, such as the factor used to sign in.
        var stillHeld = claimed == null || Arrays.stream(claimed.split(" ")).filter(a -> a.startsWith("ROLE_")).allMatch(current::contains);
        return stillHeld ? OAuth2TokenValidatorResult.success() : REVOKED;
    }
}
