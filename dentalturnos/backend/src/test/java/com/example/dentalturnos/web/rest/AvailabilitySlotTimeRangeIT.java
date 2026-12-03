package com.example.dentalturnos.web.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.AvailabilitySlot;
import com.example.dentalturnos.repository.AvailabilitySlotRepository;
import com.example.dentalturnos.service.dto.AvailabilitySlotDTO;
import com.example.dentalturnos.service.mapper.AvailabilitySlotMapper;
import jakarta.persistence.EntityManager;
import java.time.LocalTime;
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
 * A weekly availability slot must end after it starts. The JDL cannot compare two fields, so the service does.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
@Transactional
class AvailabilitySlotTimeRangeIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EntityManager em;

    @Autowired
    private AvailabilitySlotMapper mapper;

    @Autowired
    private AvailabilitySlotRepository repository;

    private AvailabilitySlotDTO dto(LocalTime start, LocalTime end) {
        AvailabilitySlot slot = AvailabilitySlotResourceIT.createEntity(em).startTime(start).endTime(end);
        return mapper.toDto(slot);
    }

    @Test
    void aValidSlotIsCreated() throws Exception {
        mvc
            .perform(post("/api/availability-slots").contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dto(LocalTime.of(9, 0), LocalTime.of(13, 0)))))
            .andExpect(status().isCreated());
    }

    @Test
    void aSlotThatEndsBeforeItStartsIsRejected() throws Exception {
        mvc
            .perform(post("/api/availability-slots").contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dto(LocalTime.of(22, 36), LocalTime.of(20, 50)))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.invalidtimerange"));
    }

    @Test
    void aSlotWithNoDurationIsRejected() throws Exception {
        mvc
            .perform(post("/api/availability-slots").contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(dto(LocalTime.of(9, 0), LocalTime.of(9, 0)))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void updatingToAnInvalidRangeIsRejectedAndKeepsTheStoredSlot() throws Exception {
        AvailabilitySlot stored = AvailabilitySlotResourceIT.createEntity(em).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(13, 0));
        em.persist(stored);
        em.flush();
        AvailabilitySlotDTO change = mapper.toDto(stored);
        change.setEndTime(LocalTime.of(8, 0));

        mvc
            .perform(put("/api/availability-slots/{id}", stored.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(change)))
            .andExpect(status().isBadRequest());

        em.clear();
        org.assertj.core.api.Assertions.assertThat(repository.findById(stored.getId()).orElseThrow().getEndTime()).isEqualTo(LocalTime.of(13, 0));
    }

    @Test
    void patchingOnlyTheEndTimeBeforeTheStoredStartIsRejected() throws Exception {
        AvailabilitySlot stored = AvailabilitySlotResourceIT.createEntity(em).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(13, 0));
        em.persist(stored);
        em.flush();

        mvc
            .perform(
                patch("/api/availability-slots/{id}", stored.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(Map.of("id", stored.getId(), "endTime", "08:00:00")))
            )
            .andExpect(status().isBadRequest());
    }
}
