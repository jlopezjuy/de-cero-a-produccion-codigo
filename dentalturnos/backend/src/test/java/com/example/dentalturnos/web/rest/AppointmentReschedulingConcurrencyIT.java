package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Spec 001, FR-011 and SC-003: when several receptionists move different appointments into the same free time at the
 * same moment, exactly one succeeds, the others get a conflict, and their originals stay booked.
 */
@IntegrationTest
@AutoConfigureMockMvc
class AppointmentReschedulingConcurrencyIT {

    private static final int THREADS = 8;
    private static final int ROUNDS = 5;
    private static final Duration HALF_HOUR = Duration.ofMinutes(30);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager em;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate tx;
    private Appointment first;

    @BeforeEach
    void createOneAppointmentToBorrowItsPatientDentistAndOffice() {
        tx = new TransactionTemplate(transactionManager);
        first = tx.execute(status -> {
            Appointment appointment = AppointmentResourceIT.createEntity(em)
                .startAt(Instant.parse("2027-07-01T11:00:00Z"))
                .endAt(Instant.parse("2027-07-01T11:30:00Z"))
                .status(AppointmentStatus.BOOKED);
            em.persist(appointment);
            return appointment;
        });
    }

    @AfterEach
    void removeWhatWeCommitted() {
        tx.executeWithoutResult(status -> {
            em.createQuery("delete from Appointment a where a.dentist.id = :id").setParameter("id", first.getDentist().getId()).executeUpdate();
            em.createQuery("delete from Patient p where p.id = :id").setParameter("id", first.getPatient().getId()).executeUpdate();
            em.createQuery("delete from Dentist d where d.id = :id").setParameter("id", first.getDentist().getId()).executeUpdate();
            em.createQuery("delete from Office o where o.id = :id").setParameter("id", first.getOffice().getId()).executeUpdate();
        });
    }

    @Test
    void whenManyAppointmentsMoveIntoTheSameTimeExactlyOneWins() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int round = 1; round <= ROUNDS; round++) {
                List<Appointment> originals = bookEightOriginals(round);
                Instant target = Instant.parse("2027-08-01T14:00:00Z").plus(Duration.ofDays(round));
                CyclicBarrier startTogether = new CyclicBarrier(THREADS);

                List<Future<Integer>> responses = new ArrayList<>();
                for (Appointment original : originals) {
                    responses.add(
                        pool.submit(() -> {
                            startTogether.await();
                            return reschedule(original.getId(), target);
                        })
                    );
                }
                List<Integer> statuses = new ArrayList<>();
                for (Future<Integer> response : responses) {
                    statuses.add(response.get());
                }

                assertThat(statuses).as("round %d: only 201 or 409", round).containsOnly(201, 409);
                assertThat(statuses.stream().filter(s -> s == 201).count()).as("round %d: winners", round).isEqualTo(1);

                long stillBooked = originals.stream().filter(o -> statusOf(o.getId()) == AppointmentStatus.BOOKED).count();
                assertThat(stillBooked).as("round %d: the seven that lost keep their original", round).isEqualTo(THREADS - 1);
            }
        } finally {
            pool.shutdownNow();
        }
        // Per round: 8 originals plus the one new appointment; plus the borrowed first appointment.
        assertThat(countAtDentist()).isEqualTo(1L + ROUNDS * (THREADS + 1));
    }

    private List<Appointment> bookEightOriginals(int round) {
        List<Appointment> originals = new ArrayList<>();
        Instant day = Instant.parse("2027-09-01T10:00:00Z").plus(Duration.ofDays(round));
        for (int i = 0; i < THREADS; i++) {
            Instant start = day.plus(Duration.ofHours(i));
            originals.add(
                tx.execute(status -> {
                    Appointment appointment = new Appointment()
                        .startAt(start)
                        .endAt(start.plus(HALF_HOUR))
                        .status(AppointmentStatus.BOOKED)
                        .patient(first.getPatient())
                        .dentist(first.getDentist())
                        .office(first.getOffice());
                    em.persist(appointment);
                    return appointment;
                })
            );
        }
        return originals;
    }

    private int reschedule(Long id, Instant start) throws Exception {
        String body = "{\"startAt\":\"" + start + "\",\"endAt\":\"" + start.plus(HALF_HOUR) + "\",\"reason\":\"Moved\"}";
        return mvc
            .perform(
                post("/api/appointments/{id}/reschedule", id)
                    .with(user("receptionist").authorities(() -> "ROLE_ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
            )
            .andReturn()
            .getResponse()
            .getStatus();
    }

    private AppointmentStatus statusOf(Long id) {
        return tx.execute(status -> em.find(Appointment.class, id).getStatus());
    }

    private long countAtDentist() {
        return tx.execute(status ->
            em
                .createQuery("select count(a) from Appointment a where a.dentist.id = :id", Long.class)
                .setParameter("id", first.getDentist().getId())
                .getSingleResult()
        );
    }
}
