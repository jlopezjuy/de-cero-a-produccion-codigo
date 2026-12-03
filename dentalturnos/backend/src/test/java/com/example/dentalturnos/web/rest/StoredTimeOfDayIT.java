package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.AvailabilitySlot;
import com.example.dentalturnos.service.mapper.AvailabilitySlotMapper;
import jakarta.persistence.EntityManager;
import java.time.LocalTime;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * A slot "08:00 to 12:00" is a wall-clock time in the clinic: the database must hold exactly that, whatever time zone the
 * server or the developer's laptop uses. Instants are UTC (hibernate.jdbc.time_zone); time-of-day columns have no zone,
 * so the JVM itself must run in UTC or Hibernate shifts them by the JVM's offset.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_ADMIN")
@Transactional
class StoredTimeOfDayIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EntityManager em;

    @Autowired
    private AvailabilitySlotMapper mapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void theJvmRunsInUtc() {
        assertThat(TimeZone.getDefault().getID()).isEqualTo("UTC");
    }

    @Test
    void aSlotIsStoredWithTheTimesThatWereSent() throws Exception {
        AvailabilitySlot slot = AvailabilitySlotResourceIT.createEntity(em).startTime(LocalTime.of(8, 0)).endTime(LocalTime.of(12, 0));

        mvc
            .perform(post("/api/availability-slots").contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(mapper.toDto(slot))))
            .andExpect(status().isCreated());

        em.flush();
        String stored = jdbc.queryForObject("select start_time::text || '-' || end_time::text from availability_slot", String.class);
        assertThat(stored).isEqualTo("08:00:00-12:00:00");
    }
}
