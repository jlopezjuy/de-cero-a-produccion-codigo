package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.Patient;
import com.example.dentalturnos.repository.PatientRepository;
import com.example.dentalturnos.service.mapper.PatientMapper;
import jakarta.persistence.EntityManager;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * A repeated document number or a patient with appointments is the client's conflict, not a server failure.
 * Letting the database raise it writes the document number into the logs.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
@Transactional
class PatientConflictIT {

    private static final String URL = "/api/patients";
    private static final String TAKEN = "TEST-30111222";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EntityManager em;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PatientMapper patientMapper;

    @Test
    void aRepeatedDocumentNumberIsAConflictThatDoesNotEchoIt() throws Exception {
        persisted(TAKEN);
        Patient other = persisted("TEST-1");
        var created = patientMapper.toDto(PatientResourceIT.createEntity().documentNumber(TAKEN));
        var updated = patientMapper.toDto(other);
        updated.setDocumentNumber(TAKEN);

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(created)))
            .andExpect(status().isConflict())
            .andExpect(content().string(not(containsString(TAKEN))));
        mvc.perform(put(URL + "/{id}", other.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(updated)))
            .andExpect(status().isConflict());
        mvc.perform(
            patch(URL + "/{id}", other.getId())
                .contentType("application/merge-patch+json")
                .content(om.writeValueAsBytes(Map.of("id", other.getId(), "documentNumber", TAKEN)))
        ).andExpect(status().isConflict());
    }

    @Test
    void savingAPatientWithItsOwnDocumentNumberStillWorks() throws Exception {
        Patient patient = persisted(TAKEN);

        mvc.perform(
            put(URL + "/{id}", patient.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsBytes(patientMapper.toDto(patient)))
        ).andExpect(status().isOk());
    }

    @Test
    void aPatientWithAppointmentsCannotBeDeleted() throws Exception {
        Appointment appointment = AppointmentResourceIT.createEntity(em);
        em.persist(appointment);
        em.flush();
        Long patientId = appointment.getPatient().getId();

        mvc.perform(delete(URL + "/{id}", patientId)).andExpect(status().isConflict());

        assertThat(patientRepository.existsById(patientId)).isTrue();
    }

    private Patient persisted(String documentNumber) {
        Patient patient = PatientResourceIT.createEntity().documentNumber(documentNumber);
        em.persist(patient);
        em.flush();
        return patient;
    }
}
