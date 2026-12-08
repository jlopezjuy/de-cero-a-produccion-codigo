package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.service.mapper.AppointmentMapper;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * The overlap rule under concurrency. These tests are not @Transactional on purpose: every request must commit
 * (or fail) in its own transaction, the way production traffic does. They clean up what they commit.
 */
@IntegrationTest
@AutoConfigureMockMvc
// The test profile has a single connection, which would serialize the requests and hide every race.
@TestPropertySource(properties = "spring.datasource.hikari.maximum-pool-size=10")
class AppointmentConcurrencyIT {

    private static final Instant ELEVEN_AM = Instant.parse("2027-05-03T14:00:00Z");
    private static final Duration HALF_HOUR = Duration.ofMinutes(30);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EntityManager em;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private AppointmentMapper appointmentMapper;

    @MockitoSpyBean
    private AppointmentRepository appointmentRepository;

    private final List<String> conflicts = new CopyOnWriteArrayList<>();
    private TransactionTemplate tx;
    private Appointment existing;

    @BeforeEach
    void bookElevenAm() {
        tx = new TransactionTemplate(transactionManager);
        existing = tx.execute(status -> {
            Appointment appointment = AppointmentResourceIT.createEntity(em)
                .startAt(ELEVEN_AM)
                .endAt(ELEVEN_AM.plus(HALF_HOUR))
                .status(AppointmentStatus.BOOKED);
            em.persist(appointment);
            return appointment;
        });
    }

    @AfterEach
    void removeWhatWeCommitted() {
        tx.executeWithoutResult(status -> {
            em.createQuery("delete from Appointment a where a.dentist.id = :id")
                .setParameter("id", existing.getDentist().getId())
                .executeUpdate();
            em.createQuery("delete from Patient p where p.id = :id").setParameter("id", existing.getPatient().getId()).executeUpdate();
            em.createQuery("delete from Dentist d where d.id = :id").setParameter("id", existing.getDentist().getId()).executeUpdate();
            em.createQuery("delete from Office o where o.id = :id").setParameter("id", existing.getOffice().getId()).executeUpdate();
        });
    }

    @Test
    void anOverlapThatSlipsPastTheServiceCheckIsStillReportedAsAConflict() throws Exception {
        // Simulates two requests that both passed the service check before either one saved.
        doReturn(false).when(appointmentRepository).existsOverlapping(any(), any(), any(), any());

        int status = postStatus(candidateAt(ELEVEN_AM.plus(Duration.ofMinutes(10))));

        assertThat(status).isEqualTo(409);
        assertThat(countAtDentist()).isEqualTo(1);
    }

    @Test
    void whenManyRequestsCompeteForTheSameSlotExactlyOneWins() throws Exception {
        int threads = 8;
        int rounds = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int round = 1; round <= rounds; round++) {
                Appointment candidate = candidateAt(ELEVEN_AM.plus(Duration.ofHours(round)));
                CyclicBarrier startTogether = new CyclicBarrier(threads);
                List<Future<Integer>> responses = new ArrayList<>();
                conflicts.clear();
                for (int i = 0; i < threads; i++) {
                    responses.add(
                        pool.submit(() -> {
                            startTogether.await();
                            return postStatus(candidate);
                        })
                    );
                }
                List<Integer> statuses = new ArrayList<>();
                for (Future<Integer> response : responses) {
                    statuses.add(response.get());
                }

                assertThat(statuses).as("round %d: no request may fail with anything but 201 or 409", round).containsOnly(201, 409);
                assertThat(
                    statuses
                        .stream()
                        .filter(s -> s == 201)
                        .count()
                )
                    .as("round %d: winners", round)
                    .isEqualTo(1);
                assertThat(conflicts)
                    .as("round %d: losers must be told about the overlap, not about a deadlock", round)
                    .allMatch(body -> body.contains("already has an active appointment"));
            }
        } finally {
            pool.shutdownNow();
        }
        assertThat(countAtDentist()).isEqualTo(1 + rounds);
    }

    @Test
    void aCancellationIsNeverOverwrittenByAConfirmationThatRacesWithIt() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 1; round <= 30; round++) {
                Appointment booked = candidateAt(ELEVEN_AM.plus(Duration.ofHours(round)));
                tx.executeWithoutResult(status -> em.persist(booked));
                CyclicBarrier startTogether = new CyclicBarrier(2);
                Future<Integer> cancellation = pool.submit(() -> {
                    startTogether.await();
                    return patchStatus(booked.getId(), AppointmentStatus.CANCELLED);
                });
                Future<Integer> confirmation = pool.submit(() -> {
                    startTogether.await();
                    return patchStatus(booked.getId(), AppointmentStatus.CONFIRMED);
                });
                int cancelled = cancellation.get();
                int confirmed = confirmation.get();

                // Either request may lose (409 for a stale version, 400 for a forbidden transition), but an
                // accepted cancellation is final.
                assertThat(List.of(cancelled, confirmed)).as("round %d", round).isSubsetOf(200, 400, 409);
                if (cancelled == 200) {
                    AppointmentStatus stored = tx.execute(status -> em.find(Appointment.class, booked.getId()).getStatus());
                    assertThat(stored).as("round %d", round).isEqualTo(AppointmentStatus.CANCELLED);
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private int patchStatus(Long id, AppointmentStatus newStatus) throws Exception {
        return mvc
            .perform(
                patch("/api/appointments/{id}", id)
                    .with(user("receptionist").authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(Map.of("id", id, "status", newStatus.name(), "cancelReason", "Patient called in")))
            )
            .andReturn()
            .getResponse()
            .getStatus();
    }

    private Appointment candidateAt(Instant start) {
        return new Appointment()
            .startAt(start)
            .endAt(start.plus(HALF_HOUR))
            .status(AppointmentStatus.BOOKED)
            .patient(existing.getPatient())
            .dentist(existing.getDentist())
            .office(existing.getOffice());
    }

    private int postStatus(Appointment appointment) throws Exception {
        var response = mvc
            .perform(
                post("/api/appointments")
                    .with(user("receptionist").authorities(() -> "ROLE_ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(appointmentMapper.toDto(appointment)))
            )
            .andReturn()
            .getResponse();
        if (response.getStatus() == 409) {
            conflicts.add(response.getContentAsString());
        }
        return response.getStatus();
    }

    private long countAtDentist() {
        return tx.execute(status ->
            em
                .createQuery("select count(a) from Appointment a where a.dentist.id = :id", Long.class)
                .setParameter("id", existing.getDentist().getId())
                .getSingleResult()
        );
    }
}
