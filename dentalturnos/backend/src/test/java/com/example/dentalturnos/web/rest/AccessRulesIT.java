package com.example.dentalturnos.web.rest;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Who may call what. The clinic's management API is for administrators only; patients use /api/me/**.
 * Rules are checked before any controller code runs, so even an invalid body gets 403, not 400.
 */
@IntegrationTest
@AutoConfigureMockMvc
class AccessRulesIT {

    private static final String ADMIN = "ROLE_ADMIN";
    private static final String PATIENT = "ROLE_PATIENT";
    private static final String USER = "ROLE_USER";

    @Autowired
    private MockMvc mvc;

    static Stream<String> managementCollections() {
        return Stream.of(
            "/api/patients",
            "/api/dentists",
            "/api/specialties",
            "/api/offices",
            "/api/availability-slots",
            "/api/appointments",
            "/api/patients/search?q=a",
            "/api/appointments/count"
        );
    }

    @ParameterizedTest
    @MethodSource("managementCollections")
    void anonymousCallersAreNotAuthenticated(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @MethodSource("managementCollections")
    void patientsCannotReadManagementData(String url) throws Exception {
        mvc.perform(get(url).with(user("a-patient").authorities(() -> PATIENT))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @MethodSource("managementCollections")
    void plainUsersCannotReadManagementData(String url) throws Exception {
        mvc.perform(get(url).with(user("a-user").authorities(() -> USER))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @MethodSource("managementCollections")
    void administratorsCanReadManagementData(String url) throws Exception {
        mvc.perform(get(url).with(user("an-admin").authorities(() -> ADMIN))).andExpect(status().isOk());
    }

    @Test
    void aPatientCannotWriteAppointmentsEvenWithAnInvalidBody() throws Exception {
        var patient = user("a-patient").authorities(() -> PATIENT);
        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content("{}").with(patient)).andExpect(status().isForbidden());
        mvc.perform(put("/api/appointments/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(patient)).andExpect(status().isForbidden());
        mvc
            .perform(patch("/api/appointments/1").contentType("application/merge-patch+json").content("{}").with(patient))
            .andExpect(status().isForbidden());
        mvc.perform(delete("/api/appointments/1").with(patient)).andExpect(status().isForbidden());
    }

    @Test
    void reschedulingIsForAdministratorsEvenWithAnInvalidBody() throws Exception {
        String url = "/api/appointments/1/reschedule";
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}").with(user("a-patient").authorities(() -> PATIENT))).andExpect(status().isForbidden());
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}").with(user("a-user").authorities(() -> USER))).andExpect(status().isForbidden());
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
    }

    @Test
    void theMeEndpointsAreForPatientsOnly() throws Exception {
        mvc.perform(get("/api/me/appointments").with(user("an-admin").authorities(() -> ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/api/me/appointments").with(user("a-user").authorities(() -> USER))).andExpect(status().isForbidden());
        mvc.perform(get("/api/me/appointments")).andExpect(status().isUnauthorized());
    }
}
