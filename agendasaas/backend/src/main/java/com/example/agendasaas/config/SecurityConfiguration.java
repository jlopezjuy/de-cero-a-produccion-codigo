package com.example.agendasaas.config;

import static org.springframework.security.config.Customizer.withDefaults;

import com.example.agendasaas.security.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;
import tech.jhipster.config.JHipsterProperties;

@Configuration
@EnableMethodSecurity(securedEnabled = true)
public class SecurityConfiguration {

    private final JHipsterProperties jHipsterProperties;

    public SecurityConfiguration(JHipsterProperties jHipsterProperties) {
        this.jHipsterProperties = jHipsterProperties;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http.cors(withDefaults())
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authz ->
                // prettier-ignore
                authz
                    .requestMatchers(HttpMethod.POST, "/api/authenticate").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/authenticate").permitAll()
                    .requestMatchers("/api/register").permitAll()
                    .requestMatchers("/api/activate").permitAll()
                    .requestMatchers("/api/account/reset-password/init").permitAll()
                    .requestMatchers("/api/account/reset-password/finish").permitAll()
                    // Before an account exists: the welcome screen and the sign-up of a customer.
                    .requestMatchers("/api/public/**").permitAll()
                    // The customer app. Customers reach nothing else of the company (see the staff reads below).
                    .requestMatchers("/api/me/**").hasAuthority(AuthoritiesConstants.CUSTOMER)
                    .requestMatchers("/api/admin/**").hasAuthority(AuthoritiesConstants.ADMIN)
                    // Platform: only the platform administrator manages companies and memberships (RF4).
                    .requestMatchers("/api/companies/**", "/api/companies", "/api/memberships/**", "/api/memberships").hasAuthority(AuthoritiesConstants.ADMIN)
                    // The brand of a company: any member reads it (GET below), only the owner changes it.
                    .requestMatchers(HttpMethod.PUT, "/api/my-company/brand").hasAuthority(AuthoritiesConstants.OWNER)
                    // Setup of a company: owners and managers write, every member reads (reads are filtered by tenant).
                    // The staff's data: a customer is authenticated too, but must not read other customers or bookings.
                    .requestMatchers(HttpMethod.GET, "/api/customers/**", "/api/customers", "/api/bookings/**", "/api/bookings", "/api/branches/**", "/api/branches", "/api/employees/**", "/api/employees", "/api/service-offerings/**", "/api/service-offerings", "/api/working-hours/**", "/api/working-hours")
                        .access((authentication, context) -> new org.springframework.security.authorization.AuthorizationDecision(
                            authentication.get().isAuthenticated() && !(authentication.get() instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) && authentication.get().getAuthorities().stream().noneMatch(a -> AuthoritiesConstants.CUSTOMER.equals(a.getAuthority()))
                        ))
                    .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                    .requestMatchers("/api/branches/**", "/api/branches", "/api/employees/**", "/api/employees", "/api/service-offerings/**", "/api/service-offerings", "/api/working-hours/**", "/api/working-hours")
                        .hasAnyAuthority(AuthoritiesConstants.OWNER, AuthoritiesConstants.MANAGER)
                    // Day to day: any member of the company.
                    .requestMatchers("/api/customers/**", "/api/customers", "/api/bookings/**", "/api/bookings")
                        .hasAnyAuthority(AuthoritiesConstants.OWNER, AuthoritiesConstants.MANAGER, AuthoritiesConstants.STAFF)
                    .requestMatchers("/api/**").authenticated()
                    .requestMatchers("/v3/api-docs/**").hasAuthority(AuthoritiesConstants.ADMIN)
                    .requestMatchers("/management/health").permitAll()
                    .requestMatchers("/management/health/**").permitAll()
                    .requestMatchers("/management/info").permitAll()
                    .requestMatchers("/management/prometheus").permitAll()
                    .requestMatchers("/management/**").hasAuthority(AuthoritiesConstants.ADMIN)
            )
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions ->
                exceptions
                    .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())
                    .accessDeniedHandler(new BearerTokenAccessDeniedHandler())
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(withDefaults()));
        return http.build();
    }
}
