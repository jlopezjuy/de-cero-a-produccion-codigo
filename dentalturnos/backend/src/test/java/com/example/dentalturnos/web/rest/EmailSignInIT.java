package com.example.dentalturnos.web.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The user cache must not remember an account under the way someone happened to type its email. */
@IntegrationTest
@AutoConfigureMockMvc
class EmailSignInIT {

    private static final String PASSWORD = "a-long-test-password";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserService userService;

    private AdminUserDTO newUser(String login, String password) {
        var dto = new AdminUserDTO();
        dto.setLogin(login);
        dto.setEmail(login + "@example.com");
        dto.setLangKey("en");
        dto.setAuthorities(Set.of(AuthoritiesConstants.USER));
        var user = userService.registerUser(dto, password);
        userService.activateRegistration(user.getActivationKey());
        return dto;
    }

    private ResultActions signIn(String username, String password) throws Exception {
        return mvc.perform(
            post("/api/authenticate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password))
        );
    }

    private static String login() {
        return "e" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void aDeletedAccountCannotSignInWithItsEmailInCapitals() throws Exception {
        var user = newUser(login(), PASSWORD);
        var typed = user.getEmail().toUpperCase(Locale.ROOT);
        signIn(typed, PASSWORD).andExpect(status().isOk());

        userService.deleteUser(user.getLogin());

        signIn(typed, PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void theOldPasswordStopsWorkingForTheEmailInCapitals() throws Exception {
        var login = login();
        var user = newUser(login, PASSWORD);
        var typed = user.getEmail().toUpperCase(Locale.ROOT);
        signIn(typed, PASSWORD).andExpect(status().isOk());

        userService.deleteUser(user.getLogin());
        newUser(login, "another-test-password");

        signIn(typed, PASSWORD).andExpect(status().isUnauthorized());
        signIn(typed, "another-test-password").andExpect(status().isOk());
    }
}
