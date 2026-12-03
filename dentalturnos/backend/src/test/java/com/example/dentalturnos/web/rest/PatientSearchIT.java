package com.example.dentalturnos.web.rest;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Patient;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reception looks patients up by document number or last name.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
@Transactional
class PatientSearchIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager em;

    @BeforeEach
    void patients() {
        patient("Graciela", "Benítez", "20111222");
        patient("Tomás", "Aguirre Benítez", "30555666");
        patient("Marta", "Villalba", "20999000");
        em.flush();
    }

    @Test
    void findsByTheStartOfTheDocumentNumber() throws Exception {
        mvc.perform(get("/api/patients/search").param("q", "2011")).andExpect(status().isOk()).andExpect(jsonPath("$[*].lastName", contains("Benítez")));
    }

    @Test
    void doesNotMatchTheMiddleOfADocumentNumber() throws Exception {
        mvc.perform(get("/api/patients/search").param("q", "1222")).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    @Test
    void findsByLastNameIgnoringCase() throws Exception {
        mvc.perform(get("/api/patients/search").param("q", "benítez")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void ordersByLastNameThenFirstName() throws Exception {
        mvc
            .perform(get("/api/patients/search").param("q", "Benítez"))
            .andExpect(jsonPath("$[*].firstName", contains("Tomás", "Graciela")));
    }

    @Test
    void aWildcardCharacterIsTextNotAPattern() throws Exception {
        mvc.perform(get("/api/patients/search").param("q", "%")).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        mvc.perform(get("/api/patients/search").param("q", "_ar")).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    @Test
    void reportsTheTotalForPaging() throws Exception {
        mvc.perform(get("/api/patients/search").param("q", "Benítez").param("size", "1")).andExpect(header().string("X-Total-Count", "2")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void aBlankSearchListsEveryone() throws Exception {
        mvc.perform(get("/api/patients/search").param("q", " ")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
    }

    private void patient(String firstName, String lastName, String documentNumber) {
        em.persist(PatientResourceIT.createEntity().firstName(firstName).lastName(lastName).documentNumber(documentNumber).email(documentNumber + "@example.com"));
    }
}
