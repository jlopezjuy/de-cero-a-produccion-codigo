package com.example.ministock.config;

import static org.springframework.security.config.Customizer.withDefaults;

import com.example.ministock.security.*;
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
                    .requestMatchers("/api/admin/**").hasAuthority(AuthoritiesConstants.ADMIN)
                    // Sellers sell and look things up; the books, the catalogue and the stock are for administrators.
                    // First match wins, so the order below matters.
                    .requestMatchers(HttpMethod.POST, "/api/sales/checkout").hasAnyAuthority(AuthoritiesConstants.ADMIN, AuthoritiesConstants.SELLER)
                    .requestMatchers(HttpMethod.POST, "/api/sales/*/cancel").hasAuthority(AuthoritiesConstants.ADMIN)
                    // Generic writes that would change sales or stock without going through the domain are closed for everyone.
                    .requestMatchers(HttpMethod.POST, "/api/sales/**", "/api/sale-items/**", "/api/stock-movements/**").denyAll()
                    .requestMatchers(HttpMethod.PUT, "/api/sales/**", "/api/sale-items/**", "/api/stock-movements/**").denyAll()
                    .requestMatchers(HttpMethod.PATCH, "/api/sales/**", "/api/sale-items/**", "/api/stock-movements/**").denyAll()
                    .requestMatchers(HttpMethod.DELETE, "/api/sales/**", "/api/sale-items/**", "/api/stock-movements/**").denyAll()
                    .requestMatchers("/api/customers/**").hasAnyAuthority(AuthoritiesConstants.ADMIN, AuthoritiesConstants.SELLER)
                    .requestMatchers(HttpMethod.GET, "/api/products/**", "/api/categories/**", "/api/sales/**", "/api/sale-items/**")
                        .hasAnyAuthority(AuthoritiesConstants.ADMIN, AuthoritiesConstants.SELLER)
                    .requestMatchers(
                        "/api/products/**",
                        "/api/categories/**",
                        "/api/suppliers/**",
                        "/api/purchases/**",
                        "/api/purchase-items/**",
                        "/api/stock-movements/**",
                        "/api/stock-adjustments/**",
                        "/api/reports/**"
                    ).hasAuthority(AuthoritiesConstants.ADMIN)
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
