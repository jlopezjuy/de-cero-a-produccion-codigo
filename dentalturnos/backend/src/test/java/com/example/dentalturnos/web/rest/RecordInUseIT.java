package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.AvailabilitySlot;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Specialty;
import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.repository.OfficeRepository;
import com.example.dentalturnos.repository.SpecialtyRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deleting a record that others still point to is the client's conflict, not a server failure.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
@Transactional
class RecordInUseIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager em;

    @Autowired
    private DentistRepository dentistRepository;

    @Autowired
    private OfficeRepository officeRepository;

    @Autowired
    private SpecialtyRepository specialtyRepository;

    @Test
    void aDentistOrOfficeWithAppointmentsCannotBeDeleted() throws Exception {
        Appointment appointment = AppointmentResourceIT.createEntity(em);
        em.persist(appointment);
        em.flush();

        assertKept(appointment.getDentist().getId(), appointment.getOffice().getId());
    }

    @Test
    void aDentistOrOfficeWithAnAgendaCannotBeDeleted() throws Exception {
        AvailabilitySlot slot = AvailabilitySlotResourceIT.createEntity(em);
        em.persist(slot);
        em.flush();

        assertKept(slot.getDentist().getId(), slot.getOffice().getId());
    }

    @Test
    void aSpecialtyThatADentistHasCannotBeDeleted() throws Exception {
        Specialty specialty = SpecialtyResourceIT.createEntity();
        em.persist(specialty);
        Dentist dentist = DentistResourceIT.createEntity().addSpecialties(specialty);
        em.persist(dentist);
        em.flush();

        mvc.perform(delete("/api/specialties/{id}", specialty.getId())).andExpect(status().isConflict());

        assertThat(specialtyRepository.existsById(specialty.getId())).isTrue();
    }

    private void assertKept(Long dentistId, Long officeId) throws Exception {
        mvc.perform(delete("/api/dentists/{id}", dentistId)).andExpect(status().isConflict());
        mvc.perform(delete("/api/offices/{id}", officeId)).andExpect(status().isConflict());

        assertThat(dentistRepository.existsById(dentistId)).isTrue();
        assertThat(officeRepository.existsById(officeId)).isTrue();
    }
}
