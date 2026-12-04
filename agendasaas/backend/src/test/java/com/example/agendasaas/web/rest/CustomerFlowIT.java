package com.example.agendasaas.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.agendasaas.IntegrationTest;
import com.example.agendasaas.domain.Booking;
import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Customer;
import com.example.agendasaas.domain.enumeration.BookingStatus;
import com.example.agendasaas.domain.enumeration.MemberRole;
import com.example.agendasaas.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * CU4 and CU5: a customer signs up in a company by its slug, sees only that company's catalogue, books a free slot
 * and cancels their own booking. Not @Transactional: see {@link TenantFixtures}.
 */
@IntegrationTest
@AutoConfigureMockMvc
class CustomerFlowIT {

    private static final String MONDAY = "2030-01-07";
    private static final String NINE_LOCAL = "2030-01-07T12:00:00Z"; // 09:00 in Buenos Aires

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EntityManager em;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder encoder;

    private TenantFixtures data;
    private Long companyA;
    private Long companyB;
    private TenantFixtures.World worldA;
    private TenantFixtures.World worldB;
    private String slugA;
    private String slugB;

    @BeforeEach
    void setUp() {
        data = new TenantFixtures(em, transactionManager, users, encoder);
        data.clean();
        companyA = data.company("Barber A");
        companyB = data.company("Studio B");
        worldA = data.world(companyA, "A");
        worldB = data.world(companyB, "B");
        slugA = data.stored(Company.class, companyA).getSlug();
        slugB = data.stored(Company.class, companyB).getSlug();
        data.member(companyA, "tn-owner-a", MemberRole.OWNER);
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    private static String signupBody(String login) {
        return (
            "{\"login\":\"" + login + "\",\"email\":\"" + login + "@example.com\",\"password\":\"" + TenantFixtures.PASSWORD +
            "\",\"fullName\":\"Ana " + login + "\",\"phone\":\"+54 11 5555 0000\"}"
        );
    }

    private int signUp(String slug, String login) throws Exception {
        return mvc
            .perform(post("/api/public/companies/{slug}/signup", slug).contentType(MediaType.APPLICATION_JSON).content(signupBody(login)))
            .andReturn()
            .getResponse()
            .getStatus();
    }

    private String login(String username, String password) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
        MvcResult result = mvc.perform(post("/api/authenticate").contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        return om.readTree(result.getResponse().getContentAsString()).get("id_token").asString();
    }

    private String customerToken(String slug, String login) throws Exception {
        assertThat(signUp(slug, login)).isEqualTo(201);
        return login(login, TenantFixtures.PASSWORD);
    }

    private MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return om.readTree(result.getResponse().getContentAsString());
    }

    private MvcResult book(String token, Long professionalId, Long serviceId, String startAt) throws Exception {
        String body = "{\"professionalId\":" + professionalId + ",\"serviceId\":" + serviceId + ",\"startAt\":\"" + startAt + "\"}";
        return mvc.perform(as(token, post("/api/me/bookings")).content(body)).andReturn();
    }

    // The welcome screen, before any account exists.

    @Test
    void theWelcomeScreenReadsTheBrandOfTheCompanyWithoutSigningIn() throws Exception {
        MvcResult result = mvc.perform(get("/api/public/companies/{slug}", slugA)).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        JsonNode company = json(result);
        assertThat(company.get("name").asString()).isEqualTo("Barber A");
        assertThat(company.get("brandColor").asString()).isEqualTo("#3A5BA0");
        assertThat(company.get("radiusPx").asInt()).isEqualTo(8);
        assertThat(company.get("timezone").asString()).isEqualTo("America/Argentina/Buenos_Aires");
        assertThat(company.has("id")).isFalse();
    }

    @Test
    void anUnknownCompanyIsNotFound() throws Exception {
        assertThat(mvc.perform(get("/api/public/companies/{slug}", "nope")).andReturn().getResponse().getStatus()).isEqualTo(404);
        assertThat(signUp("nope", "tn-ghost")).isEqualTo(404);
    }

    // Sign-up.

    @Test
    void signingUpCreatesAnActiveCustomerOfThatCompanyOnly() throws Exception {
        assertThat(signUp(slugA, "tn-ana")).isEqualTo(201);

        assertThat(data.all(Customer.class)).filteredOn(c -> c.getFullName().startsWith("Ana")).singleElement().satisfies(c -> {
            assertThat(c.getCompanyId()).isEqualTo(companyA);
            assertThat(c.getEmail()).isEqualTo("tn-ana@example.com");
        });
        String token = login("tn-ana", TenantFixtures.PASSWORD);
        String payload = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        assertThat(payload).contains("ROLE_CUSTOMER").contains("\"tenant\":" + companyA);
    }

    @Test
    void aLoginAlreadyTakenIsABadRequestAndCreatesNothingMore() throws Exception {
        assertThat(signUp(slugA, "tn-ana")).isEqualTo(201);
        long customers = data.count(Customer.class);

        assertThat(signUp(slugB, "tn-ana")).isEqualTo(400);
        assertThat(data.count(Customer.class)).isEqualTo(customers);
    }

    @Test
    void anInvalidSignUpIsABadRequest() throws Exception {
        String shortPassword = "{\"login\":\"tn-x\",\"email\":\"x@example.com\",\"password\":\"123\",\"fullName\":\"X\"}";
        String noName = "{\"login\":\"tn-y\",\"email\":\"y@example.com\",\"password\":\"" + TenantFixtures.PASSWORD + "\"}";
        for (String body : new String[] { shortPassword, noName, "{}" }) {
            int status = mvc
                .perform(post("/api/public/companies/{slug}/signup", slugA).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn()
                .getResponse()
                .getStatus();
            assertThat(status).isEqualTo(400);
        }
    }

    @Test
    void theBodyCannotChooseTheRoleOrTheCompany() throws Exception {
        String forged =
            "{\"login\":\"tn-evil\",\"email\":\"e@example.com\",\"password\":\"" + TenantFixtures.PASSWORD +
            "\",\"fullName\":\"Eve\",\"role\":\"OWNER\",\"companyId\":" + companyB + "}";
        int status = mvc
            .perform(post("/api/public/companies/{slug}/signup", slugA).contentType(MediaType.APPLICATION_JSON).content(forged))
            .andReturn()
            .getResponse()
            .getStatus();

        assertThat(status).isEqualTo(201);
        String token = login("tn-evil", TenantFixtures.PASSWORD);
        String payload = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        assertThat(payload).contains("ROLE_CUSTOMER").doesNotContain("ROLE_OWNER").contains("\"tenant\":" + companyA);
    }

    // Catalogue and availability.

    @Test
    void theCatalogueHoldsOnlyTheOwnCompanyAndNoInternalIds() throws Exception {
        String token = customerToken(slugA, "tn-ana");

        MvcResult result = mvc.perform(as(token, get("/api/me/catalog"))).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        JsonNode catalog = json(result);
        assertThat(catalog.get("company").get("name").asString()).isEqualTo("Barber A");
        assertThat(catalog.get("professionals")).hasSize(1);
        assertThat(catalog.get("professionals").get(0).get("id").asLong()).isEqualTo(worldA.employee());
        assertThat(catalog.get("services")).hasSize(1);
        assertThat(catalog.get("services").get(0).get("id").asLong()).isEqualTo(worldA.service());
        assertThat(catalog.get("services").get(0).get("durationMinutes").asInt()).isEqualTo(30);
        assertThat(result.getResponse().getContentAsString()).doesNotContain("B employee").doesNotContain("B service");
    }

    @Test
    void availabilityListsFreeStartsAndHidesTheBookedOnes() throws Exception {
        String token = customerToken(slugA, "tn-ana");

        MvcResult result = mvc
            .perform(as(token, get("/api/me/availability")).param("serviceId", "" + worldA.service()).param("professionalId", "" + worldA.employee()).param("date", MONDAY))
            .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        JsonNode slots = json(result);
        // Monday 09:00-18:00, 30-minute service, every 15 minutes; the seeded booking holds 09:00-09:30 (12:00Z is 09:00 local).
        assertThat(slots.get(0).asString()).isEqualTo("2030-01-07T12:30:00Z");
        assertThat(slots.valueStream().map(JsonNode::asString)).doesNotContain(NINE_LOCAL, "2030-01-07T12:15:00Z");
        assertThat(slots.valueStream().map(JsonNode::asString)).contains("2030-01-07T20:30:00Z");
        assertThat(slots.valueStream().map(JsonNode::asString)).doesNotContain("2030-01-07T21:00:00Z");
    }

    @Test
    void availabilityOfAnotherCompanysProfessionalIsABadRequest() throws Exception {
        String token = customerToken(slugA, "tn-ana");

        int status = mvc
            .perform(as(token, get("/api/me/availability")).param("serviceId", "" + worldA.service()).param("professionalId", "" + worldB.employee()).param("date", MONDAY))
            .andReturn()
            .getResponse()
            .getStatus();

        assertThat(status).isEqualTo(400);
    }

    // Booking and cancelling.

    @Test
    void aCustomerBooksASlotAndSeesItInTheirBookings() throws Exception {
        String token = customerToken(slugA, "tn-ana");

        MvcResult created = book(token, worldA.employee(), worldA.service(), "2030-01-07T13:00:00Z");

        assertThat(created.getResponse().getStatus()).isEqualTo(201);
        JsonNode booking = json(created);
        assertThat(booking.get("status").asString()).isEqualTo("PENDING");
        assertThat(booking.get("startAt").asString()).isEqualTo("2030-01-07T13:00:00Z");
        assertThat(booking.get("endAt").asString()).isEqualTo("2030-01-07T13:30:00Z");
        assertThat(booking.get("serviceName").asString()).isEqualTo("A service");
        assertThat(booking.get("professionalName").asString()).isEqualTo("A employee");

        JsonNode mine = json(mvc.perform(as(token, get("/api/me/bookings"))).andReturn());
        assertThat(mine).hasSize(1);
        assertThat(mine.get(0).get("id").asLong()).isEqualTo(booking.get("id").asLong());
        // The booked start is no longer offered.
        JsonNode slots = json(
            mvc
                .perform(as(token, get("/api/me/availability")).param("serviceId", "" + worldA.service()).param("professionalId", "" + worldA.employee()).param("date", MONDAY))
                .andReturn()
        );
        assertThat(slots.valueStream().map(JsonNode::asString)).doesNotContain("2030-01-07T13:00:00Z", "2030-01-07T13:15:00Z");
    }

    @Test
    void theSameSlotTwiceIsAConflict() throws Exception {
        String ana = customerToken(slugA, "tn-ana");
        String bea = customerToken(slugA, "tn-bea");

        assertThat(book(ana, worldA.employee(), worldA.service(), "2030-01-07T13:00:00Z").getResponse().getStatus()).isEqualTo(201);
        assertThat(book(bea, worldA.employee(), worldA.service(), "2030-01-07T13:15:00Z").getResponse().getStatus()).isEqualTo(409);
        assertThat(data.all(Booking.class)).hasSize(3);
    }

    @Test
    void aStartOutsideTheWorkingHoursOrInThePastIsRefused() throws Exception {
        String token = customerToken(slugA, "tn-ana");

        assertThat(book(token, worldA.employee(), worldA.service(), "2030-01-07T07:00:00Z").getResponse().getStatus()).isEqualTo(409); // 04:00 local
        assertThat(book(token, worldA.employee(), worldA.service(), "2030-01-07T20:45:00Z").getResponse().getStatus()).isEqualTo(409); // would end after 18:00
        assertThat(book(token, worldA.employee(), worldA.service(), "2020-01-06T12:00:00Z").getResponse().getStatus()).isEqualTo(409);
        assertThat(data.all(Booking.class)).hasSize(2);
    }

    @Test
    void bookingWithAnotherCompanysProfessionalOrServiceIsABadRequest() throws Exception {
        String token = customerToken(slugA, "tn-ana");

        assertThat(book(token, worldB.employee(), worldA.service(), "2030-01-07T13:00:00Z").getResponse().getStatus()).isEqualTo(400);
        assertThat(book(token, worldA.employee(), worldB.service(), "2030-01-07T13:00:00Z").getResponse().getStatus()).isEqualTo(400);
        assertThat(data.all(Booking.class)).hasSize(2);
    }

    @Test
    void theCustomerComesFromTheTokenNotFromTheBody() throws Exception {
        String ana = customerToken(slugA, "tn-ana");
        String body =
            "{\"professionalId\":" + worldA.employee() + ",\"serviceId\":" + worldA.service() +
            ",\"startAt\":\"2030-01-07T13:00:00Z\",\"customerId\":" + worldA.customer() + ",\"status\":\"CONFIRMED\"}";

        JsonNode booking = json(mvc.perform(as(ana, post("/api/me/bookings")).content(body)).andReturn());

        assertThat(booking.get("status").asString()).isEqualTo("PENDING");
        Booking stored = data.stored(Booking.class, booking.get("id").asLong());
        assertThat(stored.getCustomer().getId()).isNotEqualTo(worldA.customer());
    }

    @Test
    void aCustomerCancelsOwnBookingAndTheSlotIsFreeAgain() throws Exception {
        String token = customerToken(slugA, "tn-ana");
        long id = json(book(token, worldA.employee(), worldA.service(), "2030-01-07T13:00:00Z")).get("id").asLong();

        int status = mvc.perform(as(token, post("/api/me/bookings/{id}/cancel", id))).andReturn().getResponse().getStatus();

        assertThat(status).isEqualTo(200);
        assertThat(data.stored(Booking.class, id).getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(book(token, worldA.employee(), worldA.service(), "2030-01-07T13:00:00Z").getResponse().getStatus()).isEqualTo(201);
    }

    @Test
    void aBookingCanBeCancelledOnlyOnce() throws Exception {
        String token = customerToken(slugA, "tn-ana");
        long id = json(book(token, worldA.employee(), worldA.service(), "2030-01-07T13:00:00Z")).get("id").asLong();

        assertThat(mvc.perform(as(token, post("/api/me/bookings/{id}/cancel", id))).andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(mvc.perform(as(token, post("/api/me/bookings/{id}/cancel", id))).andReturn().getResponse().getStatus()).isEqualTo(409);
    }

    @Test
    void nobodyCancelsSomeoneElsesBookingNorAnotherCompanysOne() throws Exception {
        String ana = customerToken(slugA, "tn-ana");
        String bea = customerToken(slugA, "tn-bea");
        String cora = customerToken(slugB, "tn-cora");
        long anas = json(book(ana, worldA.employee(), worldA.service(), "2030-01-07T13:00:00Z")).get("id").asLong();

        assertThat(mvc.perform(as(bea, post("/api/me/bookings/{id}/cancel", anas))).andReturn().getResponse().getStatus()).isEqualTo(404);
        assertThat(mvc.perform(as(cora, post("/api/me/bookings/{id}/cancel", anas))).andReturn().getResponse().getStatus()).isEqualTo(404);
        assertThat(mvc.perform(as(bea, post("/api/me/bookings/{id}/cancel", worldA.booking()))).andReturn().getResponse().getStatus()).isEqualTo(404);
        assertThat(data.stored(Booking.class, anas).getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(json(mvc.perform(as(bea, get("/api/me/bookings"))).andReturn())).isEmpty();
    }

    // What a customer must never reach.

    @Test
    void aCustomerCannotReadTheStaffApis() throws Exception {
        String token = customerToken(slugA, "tn-ana");

        for (String url : new String[] { "/api/customers", "/api/bookings", "/api/branches", "/api/employees", "/api/service-offerings", "/api/working-hours", "/api/memberships", "/api/companies" }) {
            assertThat(mvc.perform(as(token, get(url))).andReturn().getResponse().getStatus()).as(url).isEqualTo(403);
        }
        assertThat(mvc.perform(as(token, post("/api/bookings")).content("{}")).andReturn().getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void staffCannotUseTheCustomerApi() throws Exception {
        String owner = login("tn-owner-a", TenantFixtures.PASSWORD);

        assertThat(mvc.perform(as(owner, get("/api/me/catalog"))).andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(mvc.perform(as(owner, get("/api/me/bookings"))).andReturn().getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void theCustomerApiNeedsAToken() throws Exception {
        assertThat(mvc.perform(get("/api/me/catalog")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(post("/api/me/bookings").contentType(MediaType.APPLICATION_JSON).content("{}")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }
}
