package com.example.dentalturnos.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.User;
import com.example.dentalturnos.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Production must never keep the accounts whose password is their own name.
 */
@IntegrationTest
@Transactional
class FactoryAccountsGuardIT {

    private static final String NEW_PASSWORD = "a-long-test-password";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void withoutAnAdminPasswordTheFactoryAccountsAreDisabled() {
        guard("").closeFactoryAccounts();

        assertThat(account("admin").isActivated()).isFalse();
        assertThat(account("user").isActivated()).isFalse();
    }

    @Test
    void theConfiguredPasswordReplacesTheFactoryOneForAdmin() {
        guard(NEW_PASSWORD).closeFactoryAccounts();

        assertThat(account("admin").isActivated()).isTrue();
        assertThat(passwordEncoder.matches(NEW_PASSWORD, account("admin").getPassword())).isTrue();
        assertThat(account("user").isActivated()).isFalse();
    }

    @Test
    void aPasswordChosenByTheOperatorIsNeverOverwritten() {
        guard(NEW_PASSWORD).closeFactoryAccounts();

        guard("another-long-password").closeFactoryAccounts();

        assertThat(passwordEncoder.matches(NEW_PASSWORD, account("admin").getPassword())).isTrue();
    }

    private FactoryAccountsGuard guard(String adminPassword) {
        return new FactoryAccountsGuard(userRepository, passwordEncoder, adminPassword);
    }

    private User account(String login) {
        return userRepository.findOneByLogin(login).orElseThrow();
    }
}
