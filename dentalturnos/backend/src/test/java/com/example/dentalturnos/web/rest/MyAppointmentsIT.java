package com.example.dentalturnos.web.rest;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.dentalturnos.IntegrationTest;
import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.domain.Patient;
import com.example.dentalturnos.domain.User;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.AuthorityRepository;
import com.example.dentalturnos.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * What a patient can do through /api/me/**, and what they cannot: other patients' appointments do not exist for them.
 * Every request carries a real token obtained from /api/authenticate.
 */
@IntegrationTest
@AutoConfigureMockMvc
@Transactional
class MyAppointmentsIT {

    private static final String TEST_PASSWORD = "test-password-1";
    private static final ZoneId CLINIC = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate BOOKING_DAY = LocalDate.now(CLINIC).plusDays(30);
    /** 09:00 clinic time, the first step of the dentist's window 09:00-12:00 on BOOKING_DAY. */
    private static final Instant NEXT_MONTH = BOOKING_DAY.atTime(9, 0).atZone(CLINIC).toInstant();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EntityManager em;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthorityRepository authorityRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Patient ana;
    private Patient beto;
    private Dentist dentist;
    private Office office;

    @BeforeEach
    void clinic() {
        ana = patientWithAccount("ana-patient", "ROLE_PATIENT", "11111111");
        beto = patientWithAccount("beto-patient", "ROLE_PATIENT", "22222222");
        dentist = DentistResourceIT.createEntity().active(true);
        em.persist(dentist);
        office = OfficeResourceIT.createEntity();
        em.persist(office);
        em.persist(
            new com.example.dentalturnos.domain.AvailabilitySlot()
                .dayOfWeek(com.example.dentalturnos.domain.enumeration.Weekday.valueOf(BOOKING_DAY.getDayOfWeek().name()))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(12, 0))
                .slotMinutes(30)
                .dentist(dentist)
                .office(office)
        );
        em.flush();
    }

    @Test
    void oneAccountCannotBeLinkedToTwoPatients() {
        User shared = userRepository.findOneByLogin("ana-patient").orElseThrow();
        Patient second = PatientResourceIT.createEntity().documentNumber("33333333").email("second@example.com").user(shared);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> {
            em.persist(second);
            em.flush();
        }).isInstanceOf(jakarta.persistence.PersistenceException.class);
    }

    // ---- reading ----

    @Test
    void aPatientListsOnlyTheirOwnAppointments() throws Exception {
        Appointment mine = appointment(ana, NEXT_MONTH, AppointmentStatus.BOOKED);
        appointment(beto, NEXT_MONTH.plus(Duration.ofHours(1)), AppointmentStatus.BOOKED);

        mvc
            .perform(get("/api/me/appointments").header("Authorization", bearer("ana-patient")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(mine.getId()));
    }

    @Test
    void aPatientCanReadTheirOwnAppointment() throws Exception {
        Appointment mine = appointment(ana, NEXT_MONTH, AppointmentStatus.BOOKED);

        mvc
            .perform(get("/api/me/appointments/{id}", mine.getId()).header("Authorization", bearer("ana-patient")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(mine.getId()));
    }

    @Test
    void aPatientCannotReadAnotherPatientsAppointment() throws Exception {
        Appointment betos = appointment(beto, NEXT_MONTH, AppointmentStatus.BOOKED);

        mvc.perform(get("/api/me/appointments/{id}", betos.getId()).header("Authorization", bearer("ana-patient"))).andExpect(status().isNotFound());
    }

    @Test
    void anUnknownAppointmentLooksTheSameAsSomeoneElsesAppointment() throws Exception {
        mvc.perform(get("/api/me/appointments/{id}", 999_999_999L).header("Authorization", bearer("ana-patient"))).andExpect(status().isNotFound());
    }

    @Test
    void anAccountWithoutPatientProfileSeesNothingAndCannotBook() throws Exception {
        account("no-profile", "ROLE_PATIENT");

        mvc
            .perform(get("/api/me/appointments").header("Authorization", bearer("no-profile")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(book("no-profile", NEXT_MONTH)).andExpect(status().isForbidden());
    }

    // ---- booking ----

    @Test
    void aPatientBooksForThemselvesAndTheStatusIsAlwaysBooked() throws Exception {
        Map<String, Object> body = bookingBody(NEXT_MONTH);
        body.put("status", "COMPLETED");
        body.put("patient", Map.of("id", beto.getId()));

        mvc
            .perform(post("/api/me/appointments").header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(body)))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.status").value("BOOKED"))
            .andExpect(jsonPath("$.patient.id").value(ana.getId()));
    }

    @Test
    void theBookedAppointmentComesBackWithNamesNotJustIds() throws Exception {
        // A real request starts with an empty persistence context; without this the test would see the entities it built.
        em.flush();
        em.clear();

        mvc
            .perform(post("/api/me/appointments").header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(bookingBody(NEXT_MONTH))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.dentist.firstName").value(dentist.getFirstName()))
            .andExpect(jsonPath("$.dentist.lastName").value(dentist.getLastName()))
            .andExpect(jsonPath("$.office.name").value(office.getName()))
            .andExpect(jsonPath("$.patient.firstName").value(ana.getFirstName()));
    }

    @Test
    void bookingAnOccupiedSlotIsAConflict() throws Exception {
        appointment(beto, NEXT_MONTH, AppointmentStatus.BOOKED);

        mvc.perform(book("ana-patient", NEXT_MONTH)).andExpect(status().isConflict());
    }

    @Test
    void bookingWithAnEndBeforeTheStartIsRejected() throws Exception {
        Map<String, Object> body = bookingBody(NEXT_MONTH);
        body.put("endAt", NEXT_MONTH.minusSeconds(60).toString());

        mvc
            .perform(post("/api/me/appointments").header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(body)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void bookingWithAnUnknownDentistIsRejected() throws Exception {
        Map<String, Object> body = bookingBody(NEXT_MONTH);
        body.put("dentistId", 999_999_999L);

        mvc
            .perform(post("/api/me/appointments").header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(body)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void bookingATimeTheDentistDoesNotOfferIsRejected() throws Exception {
        mvc.perform(book("ana-patient", NEXT_MONTH.plus(Duration.ofMinutes(10)))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("error.slotnotavailable"));
        mvc.perform(book("ana-patient", NEXT_MONTH.plus(Duration.ofHours(5)))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("error.slotnotavailable"));
    }

    @Test
    void bookingInThePastIsRejected() throws Exception {
        Instant yesterday = LocalDate.now(CLINIC).minusDays(1).atTime(9, 0).atZone(CLINIC).toInstant();

        mvc.perform(book("ana-patient", yesterday)).andExpect(status().isBadRequest());
    }

    @Test
    void bookingInAnotherOfficeThanTheWindowsIsRejected() throws Exception {
        Office other = OfficeResourceIT.createEntity().name("Consultorio 2");
        em.persist(other);
        em.flush();
        Map<String, Object> body = bookingBody(NEXT_MONTH);
        body.put("officeId", other.getId());

        mvc
            .perform(post("/api/me/appointments").header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(body)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void bookingAnInactiveDentistIsRejected() throws Exception {
        dentist.setActive(false);
        em.flush();

        mvc.perform(book("ana-patient", NEXT_MONTH)).andExpect(status().isBadRequest());
    }

    // ---- cancelling (patient, RF5) ----

    @Test
    void aPatientCancelsMoreThanADayAhead() throws Exception {
        Appointment mine = appointment(ana, Instant.now().plus(Duration.ofHours(30)).truncatedTo(ChronoUnit.MINUTES), AppointmentStatus.BOOKED);

        mvc
            .perform(post("/api/me/appointments/{id}/cancel", mine.getId()).header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Travelling\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.cancelReason").value("Travelling"));
    }

    @Test
    void aPatientCannotCancelInsideTheLastDay() throws Exception {
        Appointment mine = appointment(ana, Instant.now().plus(Duration.ofHours(2)).truncatedTo(ChronoUnit.MINUTES), AppointmentStatus.BOOKED);

        mvc
            .perform(post("/api/me/appointments/{id}/cancel", mine.getId()).header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.cancellationtoolate"));
    }

    @Test
    void aPatientCannotCancelAnotherPatientsAppointment() throws Exception {
        Appointment betos = appointment(beto, NEXT_MONTH, AppointmentStatus.BOOKED);

        mvc
            .perform(post("/api/me/appointments/{id}/cancel", betos.getId()).header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void aCompletedAppointmentCannotBeCancelled() throws Exception {
        Appointment done = appointment(ana, NEXT_MONTH, AppointmentStatus.COMPLETED);

        mvc
            .perform(post("/api/me/appointments/{id}/cancel", done.getId()).header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("error.invalidstatustransition"));
    }

    // ---- cancelling (admin) ----

    @Test
    void anAdministratorCancelsAtAnyTimeWithAReason() throws Exception {
        account("clinic-admin", "ROLE_ADMIN");
        Appointment soon = appointment(ana, Instant.now().plus(Duration.ofHours(1)).truncatedTo(ChronoUnit.MINUTES), AppointmentStatus.BOOKED);

        mvc
            .perform(post("/api/appointments/{id}/cancel", soon.getId()).header("Authorization", bearer("clinic-admin")).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Dentist is ill\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.cancelReason").value("Dentist is ill"));
    }

    @Test
    void anAdministratorMustGiveAReason() throws Exception {
        account("clinic-admin", "ROLE_ADMIN");
        Appointment soon = appointment(ana, NEXT_MONTH, AppointmentStatus.BOOKED);

        mvc
            .perform(post("/api/appointments/{id}/cancel", soon.getId()).header("Authorization", bearer("clinic-admin")).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"  \"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void aPatientCannotUseTheAdministratorCancelEndpoint() throws Exception {
        Appointment mine = appointment(ana, Instant.now().plus(Duration.ofHours(1)).truncatedTo(ChronoUnit.MINUTES), AppointmentStatus.BOOKED);

        mvc
            .perform(post("/api/appointments/{id}/cancel", mine.getId()).header("Authorization", bearer("ana-patient")).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
            .andExpect(status().isForbidden());
    }

    // ---- helpers ----

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder book(String login, Instant startAt) throws Exception {
        return post("/api/me/appointments")
            .header("Authorization", bearer(login))
            .contentType(MediaType.APPLICATION_JSON)
            .content(om.writeValueAsBytes(bookingBody(startAt)));
    }

    private Map<String, Object> bookingBody(Instant startAt) {
        return new java.util.HashMap<>(
            Map.of(
                "dentistId", dentist.getId(),
                "officeId", office.getId(),
                "startAt", startAt.toString(),
                "endAt", startAt.plus(Duration.ofMinutes(30)).toString(),
                "reason", "Check-up"
            )
        );
    }

    private Appointment appointment(Patient patient, Instant startAt, AppointmentStatus status) {
        Appointment appointment = new Appointment()
            .startAt(startAt)
            .endAt(startAt.plus(Duration.ofMinutes(30)))
            .status(status)
            .patient(patient)
            .dentist(dentist)
            .office(office);
        em.persist(appointment);
        em.flush();
        return appointment;
    }

    private Patient patientWithAccount(String login, String authority, String documentNumber) {
        User user = account(login, authority);
        Patient patient = PatientResourceIT.createEntity().documentNumber(documentNumber).email(login + "@example.com").user(user);
        em.persist(patient);
        em.flush();
        return patient;
    }

    private User account(String login, String authority) {
        User user = new User();
        user.setLogin(login);
        user.setPassword(passwordEncoder.encode(TEST_PASSWORD));
        user.setEmail(login + "@example.com");
        user.setActivated(true);
        user.setLangKey("en");
        user.setAuthorities(Set.of(authorityRepository.findById(authority).orElseThrow()));
        return userRepository.saveAndFlush(user);
    }

    private String bearer(String login) throws Exception {
        String json = mvc
            .perform(
                post("/api/authenticate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(Map.of("username", login, "password", TEST_PASSWORD)))
            )
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
        return "Bearer " + om.readTree(json).get("id_token").asString();
    }
}
