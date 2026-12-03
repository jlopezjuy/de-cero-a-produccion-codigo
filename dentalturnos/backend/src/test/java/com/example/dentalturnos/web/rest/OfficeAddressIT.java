package com.example.dentalturnos.web.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * An office may carry an optional street address of at most 120 characters.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
@Transactional
class OfficeAddressIT {

    @Autowired
    private MockMvc mvc;

    @Test
    void theAddressIsStoredAndReturned() throws Exception {
        String body = mvc
            .perform(post("/api/offices").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Main\",\"address\":\"Av. Siempre Viva 742\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.address").value("Av. Siempre Viva 742"))
            .andReturn()
            .getResponse()
            .getContentAsString();
        int id = com.jayway.jsonpath.JsonPath.read(body, "$.id");

        mvc.perform(get("/api/offices/{id}", id)).andExpect(status().isOk()).andExpect(jsonPath("$.address").value("Av. Siempre Viva 742"));
    }

    @Test
    void theAddressIsOptional() throws Exception {
        mvc
            .perform(post("/api/offices").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Annex\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.address").doesNotExist());
    }

    @Test
    void anAddressOverOneHundredTwentyCharactersIsRejected() throws Exception {
        String tooLong = "x".repeat(121);
        mvc
            .perform(post("/api/offices").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Far\",\"address\":\"" + tooLong + "\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void anAddressOfExactlyOneHundredTwentyCharactersIsAccepted() throws Exception {
        String longest = "x".repeat(120);
        mvc
            .perform(post("/api/offices").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Edge\",\"address\":\"" + longest + "\"}"))
            .andExpect(status().isCreated());
    }
}
