package com.example.dentalturnos.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Spec 001-reschedule-appointment. Not @Transactional on purpose (research R3): each request must commit or roll back
 * on its own, and the checks afterwards read what really stayed in the database, in a new transaction.
 */
@IntegrationTest
@AutoConfigureMockMvc
class AppointmentReschedulingIT {

    private static final Instant TEN_AM = Instant.parse("2027-05-10T13:00:00Z");
    private static final Duration HALF_HOUR = Duration.ofMinutes(30);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager em;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate tx;
    private Appointment original;
    private final List<Appointment> extraAppointments = new ArrayList<>();
    private final List<Dentist> extraDentists = new ArrayList<>();
    private final List<Office> extraOffices = new ArrayList<>();

    @BeforeEach
    void bookTenAm() {
        tx = new TransactionTemplate(transactionManager);
        original = tx.execute(status -> {
            Appointment appointment = AppointmentResourceIT.createEntity(em)
                .startAt(TEN_AM)
                .endAt(TEN_AM.plus(HALF_HOUR))
                .status(AppointmentStatus.BOOKED)
                .reason("Cleaning")
                .cancelReason(null);
            em.persist(appointment);
            return appointment;
        });
    }

    @AfterEach
    void removeWhatWeCommitted() {
        tx.executeWithoutResult(status -> {
            for (Dentist extra : extraDentists) {
                em.createQuery("delete from Appointment a where a.dentist.id = :id").setParameter("id", extra.getId()).executeUpdate();
            }
            em.createQuery("delete from Appointment a where a.dentist.id = :id").setParameter("id", original.getDentist().getId()).executeUpdate();
            em.createQuery("delete from Patient p where p.id = :id").setParameter("id", original.getPatient().getId()).executeUpdate();
            em.createQuery("delete from Dentist d where d.id = :id").setParameter("id", original.getDentist().getId()).executeUpdate();
            em.createQuery("delete from Office o where o.id = :id").setParameter("id", original.getOffice().getId()).executeUpdate();
            for (Dentist extra : extraDentists) {
                em.createQuery("delete from Dentist d where d.id = :id").setParameter("id", extra.getId()).executeUpdate();
            }
            for (Office extra : extraOffices) {
                em.createQuery("delete from Office o where o.id = :id").setParameter("id", extra.getId()).executeUpdate();
            }
        });
    }

    // --- User Story 1: move an appointment to a new time -----------------------------------------------------------

    @Test
    void aBookedAppointmentMovesToTheNewTime() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(original.getId(), body(newStart, newStart.plus(HALF_HOUR), "Patient asked"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(org.hamcrest.Matchers.not(original.getId().intValue())))
            .andExpect(jsonPath("$.status").value("BOOKED"))
            .andExpect(jsonPath("$.startAt").value(newStart.toString()))
            .andExpect(jsonPath("$.patient.id").value(original.getPatient().getId()))
            .andExpect(jsonPath("$.dentist.id").value(original.getDentist().getId()))
            .andExpect(jsonPath("$.office.id").value(original.getOffice().getId()));

        Appointment old = stored(original.getId());
        assertThat(old.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(old.getCancelReason()).isEqualTo("Patient asked");
        assertThat(countAtDentist()).isEqualTo(2);
    }

    @Test
    void aConfirmedAppointmentCanBeMovedToo() throws Exception {
        setStatus(original.getId(), AppointmentStatus.CONFIRMED);
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(original.getId(), body(newStart, newStart.plus(HALF_HOUR), "Dentist is out")).andExpect(status().isCreated());

        assertThat(stored(original.getId()).getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
    }

    @Test
    void anAppointmentCanMoveOntoTimeItHeldItself() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofMinutes(15));

        reschedule(original.getId(), body(newStart, newStart.plus(HALF_HOUR), "Fifteen minutes later"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.startAt").value(newStart.toString()));

        assertThat(stored(original.getId()).getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
    }

    @Test
    void theVisitReasonAndTheNamesTravelToTheNewAppointment() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(original.getId(), body(newStart, newStart.plus(HALF_HOUR), "Patient asked"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.reason").value("Cleaning"))
            .andExpect(jsonPath("$.patient.firstName").value(original.getPatient().getFirstName()))
            .andExpect(jsonPath("$.dentist.lastName").value(original.getDentist().getLastName()))
            .andExpect(jsonPath("$.office.name").value(original.getOffice().getName()));
    }

    // --- User Story 3: a failed reschedule changes nothing ---------------------------------------------------------

    @Test
    void aTimeTakenByAnotherAppointmentIsAConflictAndTheOriginalStaysBooked() throws Exception {
        Instant taken = TEN_AM.plus(Duration.ofDays(1));
        bookAtSameDentist(taken);

        reschedule(original.getId(), body(taken.plus(Duration.ofMinutes(15)), taken.plus(Duration.ofMinutes(45)), "Patient asked")).andExpect(status().isConflict());

        assertUntouched();
        assertThat(countAtDentist()).isEqualTo(2);
    }

    @Test
    void anAlreadyCancelledOrCompletedAppointmentCannotBeRescheduled() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));
        for (AppointmentStatus closed : List.of(AppointmentStatus.CANCELLED, AppointmentStatus.COMPLETED, AppointmentStatus.NO_SHOW)) {
            setStatus(original.getId(), closed);

            reschedule(original.getId(), body(newStart, newStart.plus(HALF_HOUR), "Too late"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.invalidstatustransition"));

            assertThat(stored(original.getId()).getStatus()).as("status stays %s", closed).isEqualTo(closed);
            assertThat(countAtDentist()).as("no new appointment after %s", closed).isEqualTo(1);
        }
    }

    @Test
    void anEndBeforeTheStartIsRejectedAndTheOriginalStaysBooked() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(original.getId(), body(newStart, newStart.minus(HALF_HOUR), "Typo")).andExpect(status().isBadRequest());

        assertUntouched();
    }

    @Test
    void aMissingBlankOrTooLongReasonIsRejectedAndNothingChanges() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));
        String times = "\"startAt\":\"" + newStart + "\",\"endAt\":\"" + newStart.plus(HALF_HOUR) + "\"";

        reschedule(original.getId(), "{" + times + "}").andExpect(status().isBadRequest());
        reschedule(original.getId(), "{" + times + ",\"reason\":\"   \"}").andExpect(status().isBadRequest());
        reschedule(original.getId(), "{" + times + ",\"reason\":\"" + "x".repeat(256) + "\"}").andExpect(status().isBadRequest());

        assertUntouched();
    }

    @Test
    void anUnknownDentistIsRejectedAndTheOriginalStaysBooked() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(original.getId(), bodyWith(newStart, newStart.plus(HALF_HOUR), 999_999_999L, null, "Other dentist"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.unknownreference"));

        assertUntouched();
    }

    @Test
    void anUnknownOfficeIsRejectedAndTheOriginalStaysBooked() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(original.getId(), bodyWith(newStart, newStart.plus(HALF_HOUR), null, 999_999_999L, "Other room"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.unknownreference"));

        assertUntouched();
    }

    @Test
    void anUnknownAppointmentIsNotFoundAndNothingIsCreated() throws Exception {
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(999_999_999L, body(newStart, newStart.plus(HALF_HOUR), "Ghost")).andExpect(status().isNotFound());

        assertThat(countAtDentist()).isEqualTo(1);
    }

    // --- User Story 2: another dentist or office ------------------------------------------------------------------

    @Test
    void theAppointmentCanMoveToAnotherDentistWhoseAgendaIsChecked() throws Exception {
        Dentist other = anotherDentist("OTHER-1");
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(original.getId(), bodyWith(newStart, newStart.plus(HALF_HOUR), other.getId(), null, "Dentist is out"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.dentist.id").value(other.getId()))
            .andExpect(jsonPath("$.office.id").value(original.getOffice().getId()));

        assertThat(stored(original.getId()).getDentist().getId()).as("the original keeps its dentist").isEqualTo(original.getDentist().getId());
    }

    @Test
    void aTimeFreeForTheOldDentistButTakenForTheNewOneIsAConflict() throws Exception {
        Dentist other = anotherDentist("OTHER-2");
        Instant taken = TEN_AM.plus(Duration.ofDays(1));
        bookWith(other, taken);

        reschedule(original.getId(), bodyWith(taken, taken.plus(HALF_HOUR), other.getId(), null, "Dentist is out")).andExpect(status().isConflict());

        assertUntouched();
    }

    @Test
    void theAppointmentCanMoveToAnotherOfficeKeepingTheDentist() throws Exception {
        Office other = anotherOffice("Annex");
        Instant newStart = TEN_AM.plus(Duration.ofDays(1));

        reschedule(original.getId(), bodyWith(newStart, newStart.plus(HALF_HOUR), null, other.getId(), "Room is closed"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.office.id").value(other.getId()))
            .andExpect(jsonPath("$.dentist.id").value(original.getDentist().getId()));
    }

    // --- helpers ---------------------------------------------------------------------------------------------------

    private ResultActions reschedule(Long id, String json) throws Exception {
        return mvc.perform(
            post("/api/appointments/{id}/reschedule", id)
                .with(user("receptionist").authorities(() -> "ROLE_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
        );
    }

    private static String body(Instant start, Instant end, String reason) {
        return "{\"startAt\":\"" + start + "\",\"endAt\":\"" + end + "\",\"reason\":\"" + reason + "\"}";
    }

    private static String bodyWith(Instant start, Instant end, Long dentistId, Long officeId, String reason) {
        return (
            "{\"startAt\":\"" + start + "\",\"endAt\":\"" + end + "\"" +
            (dentistId != null ? ",\"dentistId\":" + dentistId : "") +
            (officeId != null ? ",\"officeId\":" + officeId : "") +
            ",\"reason\":\"" + reason + "\"}"
        );
    }

    private void assertUntouched() {
        Appointment stored = stored(original.getId());
        assertThat(stored.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
        assertThat(stored.getCancelReason()).isNull();
        assertThat(stored.getStartAt()).isEqualTo(TEN_AM);
        assertThat(countAtDentist() - extraAppointmentsAtDentist()).as("no new appointment was created").isEqualTo(1);
    }

    private long extraAppointmentsAtDentist() {
        return extraAppointments.stream().filter(a -> a.getDentist().getId().equals(original.getDentist().getId())).count();
    }

    private void bookAtSameDentist(Instant start) {
        bookWith(original.getDentist(), start);
    }

    private void bookWith(Dentist dentist, Instant start) {
        Appointment other = tx.execute(status -> {
            Appointment appointment = new Appointment()
                .startAt(start)
                .endAt(start.plus(HALF_HOUR))
                .status(AppointmentStatus.BOOKED)
                .patient(original.getPatient())
                .dentist(dentist)
                .office(original.getOffice());
            em.persist(appointment);
            return appointment;
        });
        extraAppointments.add(other);
    }

    private Dentist anotherDentist(String licence) {
        Dentist dentist = tx.execute(status -> {
            Dentist created = new Dentist().firstName("Other").lastName("Dentist").licenseNumber(licence).active(true);
            em.persist(created);
            return created;
        });
        extraDentists.add(dentist);
        return dentist;
    }

    private Office anotherOffice(String name) {
        Office office = tx.execute(status -> {
            Office created = new Office().name(name);
            em.persist(created);
            return created;
        });
        extraOffices.add(office);
        return office;
    }

    private Appointment stored(Long id) {
        return tx.execute(status -> em.find(Appointment.class, id));
    }

    private void setStatus(Long id, AppointmentStatus newStatus) {
        tx.executeWithoutResult(status -> em.find(Appointment.class, id).setStatus(newStatus));
    }

    private long countAtDentist() {
        return tx.execute(status ->
            em
                .createQuery("select count(a) from Appointment a where a.dentist.id = :id", Long.class)
                .setParameter("id", original.getDentist().getId())
                .getSingleResult()
        );
    }
}
