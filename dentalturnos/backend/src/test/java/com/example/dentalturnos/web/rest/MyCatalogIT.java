package com.example.dentalturnos.web.rest;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.AvailabilitySlot;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.domain.Patient;
import com.example.dentalturnos.domain.Specialty;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.domain.enumeration.Weekday;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * What a patient sees when choosing an appointment: specialties, active dentists and the times still free.
 */
@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class MyCatalogIT {

    private static final ZoneId CLINIC = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final RequestPostProcessor PATIENT = user("a-patient").authorities(() -> "ROLE_PATIENT");
    /** A Monday, far enough ahead to be in the future whenever the test runs. */
    private static final LocalDate MONDAY = LocalDate.now(CLINIC)
        .plusDays(14)
        .with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager em;

    private Specialty orthodontics;
    private Specialty endodontics;
    private Dentist ferreyra;
    private Dentist sosa;
    private Dentist retired;
    private Office office;

    @BeforeEach
    void clinic() {
        orthodontics = specialty("Ortodoncia");
        endodontics = specialty("Endodoncia");
        ferreyra = dentist("Lucía", "Ferreyra", true, orthodontics);
        sosa = dentist("Martín", "Sosa", true, endodontics);
        retired = dentist("Paula", "Iglesias", false, orthodontics);
        office = OfficeResourceIT.createEntity().name("Consultorio 1");
        em.persist(office);
        em.flush();
    }

    @Test
    void listsSpecialtiesByName() throws Exception {
        mvc.perform(get("/api/me/specialties").with(PATIENT))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].name", contains("Endodoncia", "Ortodoncia")));
    }

    @Test
    void listsOnlyActiveDentistsInOrder() throws Exception {
        mvc.perform(get("/api/me/dentists").with(PATIENT))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].lastName", contains("Ferreyra", "Sosa")));
    }

    @Test
    void filtersDentistsBySpecialty() throws Exception {
        mvc.perform(get("/api/me/dentists").param("specialtyId", String.valueOf(endodontics.getId())).with(PATIENT))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].lastName", contains("Sosa")));
    }

    @Test
    void doesNotExposeTheLicenceNumber() throws Exception {
        mvc.perform(get("/api/me/dentists").with(PATIENT)).andExpect(jsonPath("$[0].licenseNumber").doesNotExist());
    }

    @Test
    void theCatalogIsForPatientsOnly() throws Exception {
        for (String url : new String[] {
            "/api/me/specialties",
            "/api/me/dentists",
            "/api/me/dentists/" + ferreyra.getId() + "/free-slots?date=" + MONDAY,
        }) {
            mvc.perform(get(url).with(user("an-admin").authorities(() -> "ROLE_ADMIN"))).andExpect(status().isForbidden());
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void freeSlotsAreTheDentistsWindowMinusWhatIsTaken() throws Exception {
        window(ferreyra, Weekday.MONDAY, "09:00", "11:00", 30);
        appointment(ferreyra, MONDAY, "09:30", AppointmentStatus.CONFIRMED);
        appointment(ferreyra, MONDAY, "10:00", AppointmentStatus.CANCELLED);

        mvc.perform(get("/api/me/dentists/{id}/free-slots", ferreyra.getId()).param("date", MONDAY.toString()).with(PATIENT))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].startAt", contains(utc(MONDAY, "09:00"), utc(MONDAY, "10:00"), utc(MONDAY, "10:30"))))
            .andExpect(jsonPath("$[0].endAt").value(utc(MONDAY, "09:30")))
            .andExpect(jsonPath("$[0].officeId").value(office.getId()))
            .andExpect(jsonPath("$[0].officeName").value("Consultorio 1"));
    }

    @Test
    void anotherDentistInAnotherOfficeDoesNotTakeTheSlot() throws Exception {
        window(ferreyra, Weekday.MONDAY, "09:00", "10:00", 30);
        Office other = OfficeResourceIT.createUpdatedEntity();
        em.persist(other);
        appointment(sosa, MONDAY, "09:00", AppointmentStatus.BOOKED, other);

        mvc.perform(get("/api/me/dentists/{id}/free-slots", ferreyra.getId()).param("date", MONDAY.toString()).with(PATIENT)).andExpect(
            jsonPath("$[*].startAt", contains(utc(MONDAY, "09:00"), utc(MONDAY, "09:30")))
        );
    }

    @Test
    void aTimeWhenTheOfficeIsOccupiedIsNotOffered() throws Exception {
        window(ferreyra, Weekday.MONDAY, "09:00", "10:00", 30);
        appointment(sosa, MONDAY, "09:00", AppointmentStatus.BOOKED);

        mvc.perform(get("/api/me/dentists/{id}/free-slots", ferreyra.getId()).param("date", MONDAY.toString()).with(PATIENT)).andExpect(
            jsonPath("$[*].startAt", contains(utc(MONDAY, "09:30")))
        );
    }

    @Test
    void aDayWithoutAWindowHasNoSlots() throws Exception {
        window(ferreyra, Weekday.TUESDAY, "09:00", "11:00", 30);

        mvc.perform(get("/api/me/dentists/{id}/free-slots", ferreyra.getId()).param("date", MONDAY.toString()).with(PATIENT))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", empty()));
    }

    @Test
    void aPastDayHasNoSlots() throws Exception {
        LocalDate lastMonday = LocalDate.now(CLINIC).minusDays(7).with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        window(ferreyra, Weekday.MONDAY, "09:00", "11:00", 30);

        mvc.perform(get("/api/me/dentists/{id}/free-slots", ferreyra.getId()).param("date", lastMonday.toString()).with(PATIENT))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", empty()));
    }

    @Test
    void aBadDateIsRejected() throws Exception {
        mvc.perform(get("/api/me/dentists/{id}/free-slots", ferreyra.getId()).param("date", "05/04/2027").with(PATIENT)).andExpect(
            status().isBadRequest()
        );
        mvc.perform(get("/api/me/dentists/{id}/free-slots", ferreyra.getId()).with(PATIENT)).andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownOrInactiveDentistIsNotFound() throws Exception {
        mvc.perform(get("/api/me/dentists/{id}/free-slots", 999_999_999L).param("date", MONDAY.toString()).with(PATIENT)).andExpect(
            status().isNotFound()
        );
        mvc.perform(get("/api/me/dentists/{id}/free-slots", retired.getId()).param("date", MONDAY.toString()).with(PATIENT)).andExpect(
            status().isNotFound()
        );
    }

    // ---- helpers ----

    private static String utc(LocalDate day, String time) {
        return day.atTime(LocalTime.parse(time)).atZone(CLINIC).toInstant().toString();
    }

    private Specialty specialty(String name) {
        Specialty specialty = SpecialtyResourceIT.createEntity().name(name);
        em.persist(specialty);
        return specialty;
    }

    private Dentist dentist(String firstName, String lastName, boolean active, Specialty specialty) {
        Dentist dentist = DentistResourceIT.createEntity()
            .firstName(firstName)
            .lastName(lastName)
            .licenseNumber("MP-" + lastName)
            .active(active);
        dentist.getSpecialtieses().add(specialty);
        em.persist(dentist);
        return dentist;
    }

    private void window(Dentist dentist, Weekday day, String start, String end, int minutes) {
        em.persist(
            new AvailabilitySlot()
                .dayOfWeek(day)
                .startTime(LocalTime.parse(start))
                .endTime(LocalTime.parse(end))
                .slotMinutes(minutes)
                .dentist(dentist)
                .office(office)
        );
        em.flush();
    }

    private void appointment(Dentist dentist, LocalDate day, String time, AppointmentStatus status) {
        appointment(dentist, day, time, status, office);
    }

    private void appointment(Dentist dentist, LocalDate day, String time, AppointmentStatus status, Office room) {
        Instant start = day.atTime(LocalTime.parse(time)).atZone(CLINIC).toInstant();
        String unique = String.valueOf(System.nanoTime());
        Patient patient = PatientResourceIT.createEntity()
            .documentNumber(unique)
            .email(unique + "@example.com");
        em.persist(patient);
        em.persist(
            new Appointment()
                .startAt(start)
                .endAt(start.plus(Duration.ofMinutes(30)))
                .status(status)
                .patient(patient)
                .dentist(dentist)
                .office(room)
        );
        em.flush();
    }
}
