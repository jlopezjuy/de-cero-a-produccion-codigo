package com.example.dentalturnos.web.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.security.AuthoritiesConstants;
import com.example.dentalturnos.service.UserService;
import com.example.dentalturnos.service.dto.AdminUserDTO;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** What happens to a session after the account changes, and to someone who keeps guessing a password. */
@IntegrationTest
@AutoConfigureMockMvc
class SessionSecurityIT {

    private static final String PASSWORD = "a-long-test-password";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserService userService;

    private AdminUserDTO newUser(String... roles) {
        var dto = new AdminUserDTO();
        dto.setLogin("s" + UUID.randomUUID().toString().substring(0, 8));
        dto.setEmail(dto.getLogin() + "@example.com");
        dto.setActivated(true);
        dto.setLangKey("en");
        dto.setAuthorities(Set.of(roles));
        var user = userService.registerUser(dto, PASSWORD);
        userService.activateRegistration(user.getActivationKey());
        dto.setId(user.getId());
        dto.setActivated(true);
        userService.updateUser(dto);
        return dto;
    }

    private void recreate(AdminUserDTO dto) {
        dto.setId(null);
        var user = userService.registerUser(dto, PASSWORD);
        userService.activateRegistration(user.getActivationKey());
        dto.setId(user.getId());
        dto.setActivated(true);
        userService.updateUser(dto);
    }

    private ResultActions signIn(String login, String password, String address) throws Exception {
        return mvc.perform(
            post("/api/authenticate")
                .with(request -> {
                    request.setRemoteAddr(address);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(login, password))
        );
    }

    private String token(String login) throws Exception {
        var header = signIn(login, PASSWORD, "10.0.0.1").andExpect(status().isOk()).andReturn().getResponse().getHeader("Authorization");
        return header;
    }

    private ResultActions account(String bearer) throws Exception {
        return mvc.perform(get("/api/account").header(HttpHeaders.AUTHORIZATION, bearer));
    }

    @Test
    void deactivatingAnAccountEndsItsSessions() throws Exception {
        var user = newUser(AuthoritiesConstants.USER);
        var bearer = token(user.getLogin());
        account(bearer).andExpect(status().isOk());

        user.setActivated(false);
        userService.updateUser(user);

        account(bearer).andExpect(status().isUnauthorized());
    }

    @Test
    void removingARoleEndsTheSessionsThatCarryIt() throws Exception {
        var user = newUser(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN);
        var bearer = token(user.getLogin());

        user.setAuthorities(Set.of(AuthoritiesConstants.USER));
        userService.updateUser(user);

        account(bearer).andExpect(status().isUnauthorized());
        account(token(user.getLogin())).andExpect(status().isOk());
    }

    @Test
    void deletingAnAccountEndsItsSessions() throws Exception {
        var user = newUser(AuthoritiesConstants.USER);
        var bearer = token(user.getLogin());

        userService.deleteUser(user.getLogin());

        account(bearer).andExpect(status().isUnauthorized());
    }

    @Test
    void anAccountCreatedAgainWithTheSameLoginDoesNotRevivePreviousSessions() throws Exception {
        var user = newUser(AuthoritiesConstants.USER);
        var bearer = token(user.getLogin());
        userService.deleteUser(user.getLogin());

        recreate(user);

        account(bearer).andExpect(status().isUnauthorized());
        account(token(user.getLogin())).andExpect(status().isOk());
    }

    @Test
    void aRenamedAccountDoesNotLendItsSessionsToWhoeverTakesTheLogin() throws Exception {
        var user = newUser(AuthoritiesConstants.USER);
        var bearer = token(user.getLogin());
        var login = user.getLogin();
        user.setLogin(login + "x");
        userService.updateUser(user);

        user.setLogin(login);
        user.setEmail("second-" + user.getEmail());
        recreate(user);

        account(bearer).andExpect(status().isUnauthorized());
    }

    @Test
    void afterFiveWrongPasswordsEvenTheRightOneWaits() throws Exception {
        var user = newUser(AuthoritiesConstants.USER);
        for (int i = 0; i < 5; i++) {
            signIn(user.getLogin(), "wrong-password-" + i, "10.9.9.9").andExpect(status().isUnauthorized());
        }

        signIn(user.getLogin(), PASSWORD, "10.9.9.9").andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        signIn(user.getLogin(), PASSWORD, "10.8.8.8").andExpect(status().isOk());
    }

    @Test
    void theEmailDoesNotGiveASecondSetOfAttempts() throws Exception {
        var user = newUser(AuthoritiesConstants.USER);
        for (int i = 0; i < 5; i++) {
            signIn(user.getLogin(), "wrong-password-" + i, "10.7.7.7").andExpect(status().isUnauthorized());
        }

        signIn(user.getEmail(), PASSWORD, "10.7.7.7").andExpect(status().isTooManyRequests());
    }

    @Test
    void guessesByEmailAlsoBlockTheLogin() throws Exception {
        var user = newUser(AuthoritiesConstants.USER);
        for (int i = 0; i < 5; i++) {
            signIn(user.getEmail().toUpperCase(Locale.ROOT), "wrong-password-" + i, "10.6.6.6").andExpect(status().isUnauthorized());
        }

        signIn(user.getLogin(), PASSWORD, "10.6.6.6").andExpect(status().isTooManyRequests());
    }
}
