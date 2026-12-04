package com.example.agendasaas.security.jwt;

import com.example.agendasaas.config.SecurityConfiguration;
import com.example.agendasaas.config.SecurityJwtConfiguration;
import com.example.agendasaas.config.WebConfigurer;
import com.example.agendasaas.management.SecurityMetersService;
import com.example.agendasaas.web.rest.AuthenticateController;
import com.example.agendasaas.repository.MembershipRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import tech.jhipster.config.JHipsterProperties;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(
    properties = {
        "jhipster.security.authentication.jwt.base64-secret=fd54a45s65fds737b9aafcb3412e07ed99b267f33413274720ddbb7f6c5e64e9f14075f2d7ed041592f0b7657baf8",
        "jhipster.security.authentication.jwt.token-validity-in-seconds=60000",
    },
    classes = {
        JHipsterProperties.class,
        WebConfigurer.class,
        SecurityConfiguration.class,
        SecurityJwtConfiguration.class,
        SecurityMetersService.class,
        AuthenticateController.class,
        JwtAuthenticationTestUtils.class,
    }
)
// The token endpoint reads memberships to add the tenant claim; this slice has no JPA.
@MockitoBean(types = MembershipRepository.class)
public @interface AuthenticationIntegrationTest {}
