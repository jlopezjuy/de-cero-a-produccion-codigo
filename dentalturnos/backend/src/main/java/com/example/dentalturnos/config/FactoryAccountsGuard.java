package com.example.dentalturnos.config;

import com.example.dentalturnos.domain.User;
import com.example.dentalturnos.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * JHipster seeds the accounts admin/admin and user/user in every environment. In production this closes them
 * before the web server accepts the first request: admin takes the password from APPLICATION_ADMIN_PASSWORD,
 * or is disabled when there is none, and user is disabled.
 */
public class FactoryAccountsGuard {

    private static final Logger LOG = LoggerFactory.getLogger(FactoryAccountsGuard.class);

    private static final int MIN_ADMIN_PASSWORD_LENGTH = 12;

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final String adminPassword;

    public FactoryAccountsGuard(UserRepository userRepository, PasswordEncoder passwordEncoder, String adminPassword) {
        if (!adminPassword.isEmpty() && adminPassword.length() < MIN_ADMIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("APPLICATION_ADMIN_PASSWORD must have at least " + MIN_ADMIN_PASSWORD_LENGTH + " characters");
        }
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
    }

    public void closeFactoryAccounts() {
        userRepository
            .findOneByLogin("admin")
            .filter(admin -> hasFactoryPassword(admin))
            .ifPresent(this::secureAdmin);
        userRepository
            .findOneByLogin("user")
            .filter(user -> hasFactoryPassword(user))
            .ifPresent(this::disable);
    }

    private boolean hasFactoryPassword(User account) {
        return passwordEncoder.matches(account.getLogin(), account.getPassword());
    }

    private void secureAdmin(User admin) {
        if (adminPassword.isEmpty()) {
            disable(admin);
            return;
        }
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setActivated(true);
        userRepository.save(admin);
        LOG.info("The factory password of 'admin' was replaced");
    }

    private void disable(User account) {
        account.setActivated(false);
        userRepository.save(account);
        LOG.warn("Account '{}' still had its factory password and was disabled", account.getLogin());
    }

    @Configuration
    @Profile("prod")
    static class Production {

        @Bean
        SmartInitializingSingleton closeFactoryAccountsOnStartup(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            PlatformTransactionManager transactionManager,
            @Value("${APPLICATION_ADMIN_PASSWORD:}") String adminPassword
        ) {
            FactoryAccountsGuard guard = new FactoryAccountsGuard(userRepository, passwordEncoder, adminPassword);
            // SmartInitializingSingleton runs after Liquibase and before the web server starts listening.
            return () -> new TransactionTemplate(transactionManager).executeWithoutResult(status -> guard.closeFactoryAccounts());
        }
    }
}
