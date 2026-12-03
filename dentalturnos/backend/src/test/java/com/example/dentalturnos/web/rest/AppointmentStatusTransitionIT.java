package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.mapper.AppointmentMapper;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Business rule RF6 through the REST API: status changes follow the allowed transitions; anything else is a 400.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
@Transactional
class AppointmentStatusTransitionIT {

    private static final Instant TEN_AM = Instant.parse("2027-04-05T13:00:00Z");

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EntityManager em;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentMapper appointmentMapper;

    @Autowired
    private MockMvc mvc;

    @Test
    void putMovesBookedToConfirmed() throws Exception {
        Appointment appointment = persisted(AppointmentStatus.BOOKED);

        putStatus(appointment, AppointmentStatus.CONFIRMED).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void putRejectsCancelledToConfirmedAndKeepsTheStoredStatus() throws Exception {
        Appointment appointment = persisted(AppointmentStatus.CANCELLED);

        putStatus(appointment, AppointmentStatus.CONFIRMED).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("error.invalidstatustransition"));

        assertThat(storedStatus(appointment)).isEqualTo(AppointmentStatus.CANCELLED);
    }

    @Test
    void putRejectsSkippingConfirmation() throws Exception {
        Appointment appointment = persisted(AppointmentStatus.BOOKED);

        putStatus(appointment, AppointmentStatus.COMPLETED).andExpect(status().isBadRequest());

        assertThat(storedStatus(appointment)).isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void putKeepingTheSameStatusIsNotATransition() throws Exception {
        Appointment appointment = persisted(AppointmentStatus.CANCELLED);
        AppointmentDTO dto = appointmentMapper.toDto(appointment);
        dto.setCancelReason("Patient called in");

        mvc
            .perform(put("/api/appointments/{id}", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dto)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void patchRejectsNoShowToCompleted() throws Exception {
        Appointment appointment = persisted(AppointmentStatus.NO_SHOW);

        mvc
            .perform(
                patch("/api/appointments/{id}", appointment.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(Map.of("id", appointment.getId(), "status", "COMPLETED")))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.invalidstatustransition"));

        assertThat(storedStatus(appointment)).isEqualTo(AppointmentStatus.NO_SHOW);
    }

    private Appointment persisted(AppointmentStatus status) {
        Appointment appointment = AppointmentResourceIT.createEntity(em).startAt(TEN_AM).endAt(TEN_AM.plus(Duration.ofMinutes(30))).status(status);
        em.persist(appointment);
        em.flush();
        em.clear();
        return appointment;
    }

    private ResultActions putStatus(Appointment appointment, AppointmentStatus newStatus) throws Exception {
        AppointmentDTO dto = appointmentMapper.toDto(appointment);
        dto.setStatus(newStatus);
        return mvc.perform(
            put("/api/appointments/{id}", appointment.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dto))
        );
    }

    private AppointmentStatus storedStatus(Appointment appointment) {
        em.clear();
        return appointmentRepository.findById(appointment.getId()).orElseThrow().getStatus();
    }
}
