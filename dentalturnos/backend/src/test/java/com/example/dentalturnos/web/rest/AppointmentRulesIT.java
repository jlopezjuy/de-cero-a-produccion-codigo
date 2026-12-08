package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.mapper.AppointmentMapper;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Rules the generated CRUD endpoints must respect, not only the dedicated ones.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
@Transactional
class AppointmentRulesIT {

    private static final String URL = "/api/appointments";
    private static final Instant START = Instant.parse("2027-04-05T12:00:00Z");
    private static final long MISSING_ID = Long.MAX_VALUE;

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

    @ParameterizedTest
    @EnumSource(value = AppointmentStatus.class, names = "BOOKED", mode = EnumSource.Mode.EXCLUDE)
    void aNewAppointmentMustStartAsBooked(AppointmentStatus initial) throws Exception {
        AppointmentDTO dto = appointmentMapper.toDto(appointment(initial));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dto))).andExpect(
            status().isBadRequest()
        );

        assertThat(appointmentRepository.count()).isZero();
    }

    @ParameterizedTest
    @EnumSource(value = AppointmentStatus.class, names = { "COMPLETED", "NO_SHOW" })
    void aClosedAppointmentCannotBeRewrittenOrDeleted(AppointmentStatus closed) throws Exception {
        Appointment stored = persisted(closed);
        AppointmentDTO rewritten = appointmentMapper.toDto(stored);
        rewritten.setReason("rewritten");

        mvc.perform(
            put(URL + "/{id}", stored.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsBytes(rewritten))
        ).andExpect(status().isConflict());
        mvc.perform(
            patch(URL + "/{id}", stored.getId())
                .contentType("application/merge-patch+json")
                .content(om.writeValueAsBytes(Map.of("id", stored.getId(), "reason", "rewritten")))
        ).andExpect(status().isConflict());
        mvc.perform(delete(URL + "/{id}", stored.getId())).andExpect(status().isConflict());

        em.clear();
        assertThat(appointmentRepository.findById(stored.getId()).orElseThrow().getReason()).isNotEqualTo("rewritten");
    }

    @Test
    void cancellingThroughPutOrPatchAlsoNeedsAReason() throws Exception {
        Appointment stored = persisted(AppointmentStatus.BOOKED);
        stored.setCancelReason(null);
        em.flush();
        AppointmentDTO cancelled = appointmentMapper.toDto(stored);
        cancelled.setStatus(AppointmentStatus.CANCELLED);

        mvc.perform(
            put(URL + "/{id}", stored.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsBytes(cancelled))
        ).andExpect(status().isBadRequest());
        mvc.perform(
            patch(URL + "/{id}", stored.getId())
                .contentType("application/merge-patch+json")
                .content(om.writeValueAsBytes(Map.of("id", stored.getId(), "status", "CANCELLED")))
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = { "patient", "dentist", "office" })
    void aReferenceThatDoesNotExistIsABadRequest(String reference) throws Exception {
        Map<String, Object> body = om.convertValue(appointmentMapper.toDto(appointment(AppointmentStatus.BOOKED)), Map.class);
        body.put(reference, Map.of("id", MISSING_ID));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(body))).andExpect(
            status().isBadRequest()
        );
    }

    @Test
    void patchCanMoveAnAppointmentToAnotherPatient() throws Exception {
        Appointment stored = persisted(AppointmentStatus.BOOKED);
        var other = PatientResourceIT.createUpdatedEntity();
        em.persist(other);
        em.flush();

        mvc.perform(
            patch(URL + "/{id}", stored.getId())
                .contentType("application/merge-patch+json")
                .content(om.writeValueAsBytes(Map.of("id", stored.getId(), "patient", Map.of("id", other.getId()))))
        ).andExpect(status().isOk());

        em.clear();
        assertThat(appointmentRepository.findById(stored.getId()).orElseThrow().getPatient().getId()).isEqualTo(other.getId());
    }

    @Test
    void anAppointmentMustLastSomeTime() throws Exception {
        AppointmentDTO instant = appointmentMapper.toDto(appointment(AppointmentStatus.BOOKED));
        instant.setEndAt(instant.getStartAt());

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(instant))).andExpect(
            status().isBadRequest()
        );

        assertThat(appointmentRepository.count()).isZero();
    }

    /** An empty time range overlaps nothing, so the exclusion constraints cannot catch it: the table needs its own check. */
    @Test
    void theDatabaseRejectsAZeroLengthAppointmentToo() {
        Appointment instant = appointment(AppointmentStatus.BOOKED).endAt(START);

        assertThatThrownBy(() -> appointmentRepository.saveAndFlush(instant))
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasStackTraceContaining("appointment_positive_duration");
    }

    private Appointment appointment(AppointmentStatus initial) {
        return AppointmentResourceIT.createEntity(em).startAt(START).endAt(START.plusSeconds(1800)).status(initial);
    }

    private Appointment persisted(AppointmentStatus initial) {
        Appointment appointment = appointment(initial);
        em.persist(appointment);
        em.flush();
        return appointment;
    }
}
