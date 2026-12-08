package com.example.dentalturnos.security.jwt;

import com.example.dentalturnos.config.SecurityConfiguration;
import com.example.dentalturnos.config.SecurityJwtConfiguration;
import com.example.dentalturnos.config.WebConfigurer;
import com.example.dentalturnos.management.SecurityMetersService;
import com.example.dentalturnos.repository.UserRepository;
import com.example.dentalturnos.web.rest.AuthenticateController;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
        com.example.dentalturnos.security.LoginThrottle.class,
        com.example.dentalturnos.config.ClockConfiguration.class,
        JwtAuthenticationTestUtils.class,
    }
)
// The controller looks up the account behind an email; these tests have no database.
@MockitoBean(types = UserRepository.class)
public @interface AuthenticationIntegrationTest {}
