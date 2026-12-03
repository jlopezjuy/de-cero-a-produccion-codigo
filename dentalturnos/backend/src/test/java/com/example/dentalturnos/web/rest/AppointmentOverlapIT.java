package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.service.mapper.AppointmentMapper;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Business rule: a dentist cannot have two active appointments whose time ranges overlap.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
class AppointmentOverlapIT {

    private static final String ENTITY_API_URL = "/api/appointments";
    private static final Instant NINE_AM = Instant.parse("2027-03-01T12:00:00Z");
    private static final Duration HALF_HOUR = Duration.ofMinutes(30);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EntityManager em;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentMapper appointmentMapper;

    @Autowired
    private MockMvc restAppointmentMockMvc;

    private Appointment existing;

    @BeforeEach
    void bookNineAm() {
        existing = appointmentAt(NINE_AM);
        em.persist(existing);
        em.flush();
    }

    @Test
    @Transactional
    void rejectsOverlappingAppointmentForSameDentist() throws Exception {
        long countBefore = appointmentRepository.count();

        postAppointment(appointmentAt(NINE_AM.plus(Duration.ofMinutes(15))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("The dentist already has an active appointment in that time range."));

        assertThat(appointmentRepository.count()).isEqualTo(countBefore);
    }

    @Test
    @Transactional
    void acceptsAppointmentThatStartsWhenThePreviousOneEnds() throws Exception {
        postAppointment(appointmentAt(NINE_AM.plus(HALF_HOUR))).andExpect(status().isCreated());
    }

    @Test
    @Transactional
    void acceptsSameTimeWhenThePreviousAppointmentWasCancelled() throws Exception {
        existing.setStatus(AppointmentStatus.CANCELLED);
        em.flush();

        postAppointment(appointmentAt(NINE_AM)).andExpect(status().isCreated());
    }

    @Test
    @Transactional
    void acceptsSameTimeForAnotherDentist() throws Exception {
        Dentist other = DentistResourceIT.createUpdatedEntity();
        em.persist(other);
        Appointment sameTime = appointmentAt(NINE_AM);
        sameTime.setDentist(other);
        sameTime.setOffice(anotherOffice());

        postAppointment(sameTime).andExpect(status().isCreated());
    }

    @Test
    @Transactional
    void rejectsSameOfficeAtTheSameTimeEvenWithAnotherDentist() throws Exception {
        Dentist other = DentistResourceIT.createUpdatedEntity();
        em.persist(other);
        Appointment sameOffice = appointmentAt(NINE_AM);
        sameOffice.setDentist(other);

        postAppointment(sameOffice)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("The office already has an active appointment in that time range."));
    }

    @Test
    @Transactional
    void databaseRejectsOverlapEvenWhenTheServiceIsBypassed() {
        Appointment overlapping = appointmentAt(NINE_AM.plus(Duration.ofMinutes(10)));

        assertThatThrownBy(() -> appointmentRepository.saveAndFlush(overlapping)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void rejectsAppointmentThatEndsBeforeItStarts() throws Exception {
        Appointment backwards = appointmentAt(NINE_AM).endAt(NINE_AM.minus(HALF_HOUR));

        postAppointment(backwards).andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void patchMovingAnAppointmentIntoAnOccupiedSlotIsAConflict() throws Exception {
        Appointment tenAm = appointmentAt(NINE_AM.plus(Duration.ofHours(1)));
        em.persist(tenAm);
        em.flush();
        em.clear();

        Instant newStart = NINE_AM.plus(Duration.ofMinutes(15));
        restAppointmentMockMvc
            .perform(
                patch(ENTITY_API_URL + "/{id}", tenAm.getId())
                    .contentType("application/merge-patch+json")
                    .content(
                        om.writeValueAsBytes(
                            Map.of("id", tenAm.getId(), "startAt", newStart.toString(), "endAt", newStart.plus(HALF_HOUR).toString())
                        )
                    )
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("The dentist already has an active appointment in that time range."));
    }

    private Office anotherOffice() {
        Office office = OfficeResourceIT.createUpdatedEntity();
        em.persist(office);
        return office;
    }

    private Appointment appointmentAt(Instant start) {
        return AppointmentResourceIT.createEntity(em).startAt(start).endAt(start.plus(HALF_HOUR)).status(AppointmentStatus.BOOKED);
    }

    private ResultActions postAppointment(Appointment appointment) throws Exception {
        return restAppointmentMockMvc.perform(
            post(ENTITY_API_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsBytes(appointmentMapper.toDto(appointment)))
        );
    }
}
