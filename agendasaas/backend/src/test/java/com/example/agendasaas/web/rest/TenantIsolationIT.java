package com.example.agendasaas.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.example.agendasaas.IntegrationTest;
import com.example.agendasaas.domain.*;
import com.example.agendasaas.domain.enumeration.MemberRole;
import com.example.agendasaas.repository.UserRepository;
import com.example.agendasaas.web.rest.TenantFixtures.World;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * RF1-RF3, RF5, RNF1, CU7: one company never sees, changes or references another company's rows.
 * End to end on purpose: a real login, the real JWT and real REST calls. Not @Transactional: see {@link TenantFixtures}.
 */
@IntegrationTest
@AutoConfigureMockMvc
class TenantIsolationIT {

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
    private World a;
    private World b;
    private String ownerA;
    private String staffA;
    private String ownerB;

    /** The six tenant-owned resources: path, entity, and the id of company B's row of each kind. */
    record Resource(String path, Class<?> entity, java.util.function.Function<World, Long> idIn) {
        @Override
        public String toString() {
            return path;
        }
    }

    static Stream<Resource> resources() {
        return Stream.of(
            new Resource("/api/branches", Branch.class, World::branch),
            new Resource("/api/employees", Employee.class, World::employee),
            new Resource("/api/service-offerings", ServiceOffering.class, World::service),
            new Resource("/api/working-hours", WorkingHours.class, World::hours),
            new Resource("/api/customers", Customer.class, World::customer),
            new Resource("/api/bookings", Booking.class, World::booking)
        );
    }

    @BeforeEach
    void setUp() {
        data = new TenantFixtures(em, transactionManager, users, encoder);
        data.clean();
        Long companyA = data.company("Company A");
        Long companyB = data.company("Company B");
        a = data.world(companyA, "A");
        b = data.world(companyB, "B");
        ownerA = data.member(companyA, "tn-owner-a", MemberRole.OWNER);
        staffA = data.member(companyA, "tn-staff-a", MemberRole.STAFF);
        ownerB = data.member(companyB, "tn-owner-b", MemberRole.OWNER);
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    // --- helpers: a real login, then real requests with the token it returned ---

    private String login(String username) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + TenantFixtures.PASSWORD + "\"}";
        String json = mvc.perform(post("/api/authenticate").contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getContentAsString();
        return om.readTree(json).get("id_token").asString();
    }

    private MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private int status(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andReturn().getResponse().getStatus();
    }

    private JsonNode json(MockHttpServletRequestBuilder request) throws Exception {
        return om.readTree(mvc.perform(request).andReturn().getResponse().getContentAsString());
    }

    private List<Long> idsListed(String token, String path) throws Exception {
        return json(as(token, get(path + "?size=100"))).valueStream().map(n -> n.get("id").asLong()).toList();
    }

    // --- RF1: every read is filtered ---

    @ParameterizedTest
    @MethodSource("resources")
    void aCompanyListsOnlyItsOwnRows(Resource resource) throws Exception {
        List<Long> listed = idsListed(login(ownerA), resource.path());

        assertThat(listed).containsExactly(resource.idIn().apply(a)).doesNotContain(resource.idIn().apply(b));
    }

    @ParameterizedTest
    @MethodSource("resources")
    void readingAnotherCompanysRowByIdIsNotFound(Resource resource) throws Exception {
        assertThat(status(as(login(ownerA), get(resource.path() + "/" + resource.idIn().apply(b))))).isEqualTo(404);
        assertThat(status(as(login(ownerA), get(resource.path() + "/" + resource.idIn().apply(a))))).isEqualTo(200);
    }

    @ParameterizedTest
    @MethodSource("resources")
    void deletingAnotherCompanysRowChangesNothing(Resource resource) throws Exception {
        long before = data.count(resource.entity());

        int status = status(as(login(ownerA), delete(resource.path() + "/" + resource.idIn().apply(b))));

        assertThat(status).isIn(204, 404); // JHipster answers 204 for a delete of nothing; both leave the data alone
        assertThat(data.stored(resource.entity(), resource.idIn().apply(b))).isNotNull();
        assertThat(data.count(resource.entity())).isEqualTo(before);
    }

    @Test
    void updatingAnotherCompanysRowIsRejectedAndTheDataStaysTheSame() throws Exception {
        String name = data.stored(Customer.class, b.customer()).getFullName();
        String body = "{\"id\":" + b.customer() + ",\"fullName\":\"Hijacked\"}";

        int put = status(as(login(ownerA), put("/api/customers/" + b.customer()).content(body)));
        int patch = status(as(login(ownerA), patch("/api/customers/" + b.customer()).content(body).contentType("application/merge-patch+json")));

        assertThat(put).isBetween(400, 499);
        assertThat(patch).isBetween(400, 499);
        assertThat(data.stored(Customer.class, b.customer()).getFullName()).isEqualTo(name);
    }

    // --- RF2: the company is never taken from the request ---

    @Test
    void aNewRowBelongsToTheCompanyOfTheTokenWhateverTheBodySays() throws Exception {
        String token = login(ownerA);

        // No company in the body: it is filled from the token.
        assertThat(status(as(token, post("/api/customers").content("{\"fullName\":\"Walk-in\"}")))).isEqualTo(201);
        Customer created = data.all(Customer.class).stream().filter(c -> "Walk-in".equals(c.getFullName())).findFirst().orElseThrow();
        assertThat(created.getCompanyId()).isEqualTo(a.company());

        // A company of someone else in the body is refused outright and nothing is written.
        String forged = "{\"fullName\":\"Planted\",\"company\":{\"id\":" + b.company() + "}}";
        assertThat(status(as(token, post("/api/customers").content(forged)))).isEqualTo(403);
        assertThat(data.all(Customer.class)).noneMatch(c -> "Planted".equals(c.getFullName()));
    }

    // --- RF3: no valid tenant, nothing seen and nothing written ---

    @Test
    void aUserWithoutMembershipSeesNothingAndWritesNothing() throws Exception {
        String token = login(data.loner("tn-loner"));
        long before = data.count(Customer.class);

        for (var resource : resources().toList()) {
            assertThat(status(as(token, get(resource.path())))).as(resource.path()).isIn(200, 403);
            assertThat(idsListed(token, resource.path())).as(resource.path()).isEmpty();
        }
        assertThat(status(as(token, post("/api/customers").content("{\"fullName\":\"Nobody\"}")))).isIn(400, 403);
        assertThat(data.count(Customer.class)).isEqualTo(before);
    }

    @Test
    void aUserWithTwoActiveMembershipsGetsNoTenantInsteadOfGuessingOne() throws Exception {
        data.member(b.company(), "tn-owner-a", MemberRole.MANAGER); // tn-owner-a now works for both companies

        String token = login("tn-owner-a");

        assertThat(idsListed(token, "/api/customers")).isEmpty();
    }

    @Test
    void anInactiveMembershipDoesNotGiveAccess() throws Exception {
        data.inTx(() -> em.createQuery("update Membership m set m.active = false where m.user.login = 'tn-owner-a'").executeUpdate());

        assertThat(idsListed(login(ownerA), "/api/customers")).isEmpty();
    }

    @Test
    void aTokenWithoutTheTenantClaimIsTreatedAsNoTenant() throws Exception {
        // A platform administrator has no membership: they manage companies, but see no business data.
        data.inTx(() -> {
            User admin = UserResourceIT.createEntity();
            admin.setLogin("tn-platform-admin");
            admin.setPassword(encoder.encode(TenantFixtures.PASSWORD));
            admin.setActivated(true);
            admin.setAuthorities(java.util.Set.of(em.getReference(Authority.class, "ROLE_ADMIN"), em.getReference(Authority.class, "ROLE_USER")));
            users.save(admin);
        });
        String token = login("tn-platform-admin");

        assertThat(status(as(token, get("/api/companies")))).isEqualTo(200);
        assertThat(idsListed(token, "/api/customers")).isEmpty();
    }

    // --- RF4 and roles ---

    @Test
    void onlyThePlatformAdministratorManagesCompaniesAndMemberships() throws Exception {
        String token = login(ownerA);

        assertThat(status(as(token, get("/api/companies")))).isEqualTo(403);
        assertThat(status(as(token, post("/api/companies").content("{\"name\":\"Mine\"}")))).isEqualTo(403);
        assertThat(status(as(token, get("/api/memberships")))).isEqualTo(403);
        assertThat(status(as(token, delete("/api/companies/" + b.company())))).isEqualTo(403);
        assertThat(data.stored(Company.class, b.company())).isNotNull();
    }

    @Test
    void staffReadsAndHandlesBookingsButOnlyOwnersAndManagersChangeTheSetup() throws Exception {
        String token = login(staffA);

        assertThat(idsListed(token, "/api/bookings")).containsExactly(a.booking());
        assertThat(status(as(token, post("/api/customers").content("{\"fullName\":\"Walk-in\"}")))).isEqualTo(201);
        assertThat(status(as(token, post("/api/branches").content("{\"name\":\"Nope\"}")))).isEqualTo(403);
        assertThat(status(as(token, delete("/api/employees/" + a.employee())))).isEqualTo(403);
        assertThat(data.stored(Employee.class, a.employee())).isNotNull();
    }

    // --- RF5: a booking cannot point at another company's rows ---

    private String bookingBody(Long branch, Long employee, Long service, Long customer, String start, String end) {
        return (
            "{\"startAt\":\"" + start + "\",\"endAt\":\"" + end + "\",\"status\":\"PENDING\"" +
            ",\"branch\":{\"id\":" + branch + "},\"employee\":{\"id\":" + employee + "},\"service\":{\"id\":" + service + "},\"customer\":{\"id\":" + customer + "}}"
        );
    }

    @Test
    void aBookingCannotReferenceARowOfAnotherCompany() throws Exception {
        String token = login(ownerA);
        long before = data.count(Booking.class);
        String start = "2030-02-04T12:00:00Z";
        String end = "2030-02-04T12:30:00Z";

        assertThat(status(as(token, post("/api/bookings").content(bookingBody(a.branch(), a.employee(), a.service(), b.customer(), start, end))))).as("customer of B").isBetween(400, 404);
        assertThat(status(as(token, post("/api/bookings").content(bookingBody(a.branch(), b.employee(), a.service(), a.customer(), start, end))))).as("employee of B").isBetween(400, 404);
        assertThat(status(as(token, post("/api/bookings").content(bookingBody(a.branch(), a.employee(), b.service(), a.customer(), start, end))))).as("service of B").isBetween(400, 404);
        assertThat(status(as(token, post("/api/bookings").content(bookingBody(b.branch(), a.employee(), a.service(), a.customer(), start, end))))).as("branch of B").isBetween(400, 404);
        assertThat(data.count(Booking.class)).isEqualTo(before);

        assertThat(status(as(token, post("/api/bookings").content(bookingBody(a.branch(), a.employee(), a.service(), a.customer(), start, end))))).as("all of A").isEqualTo(201);
    }

    @Test
    void anEmployeeCannotBeAttachedToAnotherCompanysBranchNorHoursToItsEmployee() throws Exception {
        String token = login(ownerA);
        long employees = data.count(Employee.class);
        long hours = data.count(WorkingHours.class);

        assertThat(status(as(token, post("/api/employees").content("{\"displayName\":\"Spy\",\"active\":true,\"branch\":{\"id\":" + b.branch() + "}}")))).isBetween(400, 404);
        assertThat(
            status(as(token, post("/api/working-hours").content("{\"weekday\":\"TUESDAY\",\"startTime\":\"09:00:00\",\"endTime\":\"12:00:00\",\"employee\":{\"id\":" + b.employee() + "}}")))
        ).isBetween(400, 404);

        assertThat(data.count(Employee.class)).isEqualTo(employees);
        assertThat(data.count(WorkingHours.class)).isEqualTo(hours);
    }

    // --- RF6: one employee, one booking at a time ---

    @Test
    void anEmployeeCannotHaveTwoOverlappingBookings() throws Exception {
        String token = login(ownerA);
        // The fixture already has 12:00-12:30 on 2030-01-07.
        String overlapping = bookingBody(a.branch(), a.employee(), a.service(), a.customer(), "2030-01-07T12:15:00Z", "2030-01-07T12:45:00Z");
        String touching = bookingBody(a.branch(), a.employee(), a.service(), a.customer(), "2030-01-07T12:30:00Z", "2030-01-07T13:00:00Z");

        assertThat(status(as(token, post("/api/bookings").content(overlapping)))).isEqualTo(409);
        assertThat(status(as(token, post("/api/bookings").content(touching)))).isEqualTo(201);
    }

    @Test
    void aCancelledBookingFreesTheEmployeesTime() throws Exception {
        String token = login(ownerA);
        data.inTx(() -> em.createQuery("update Booking b set b.status = 'CANCELLED' where b.id = :id").setParameter("id", a.booking()).executeUpdate());

        String same = bookingBody(a.branch(), a.employee(), a.service(), a.customer(), "2030-01-07T12:00:00Z", "2030-01-07T12:30:00Z");

        assertThat(status(as(token, post("/api/bookings").content(same)))).isEqualTo(201);
    }

    @Test
    void theSameTimeForADifferentEmployeeIsFine() throws Exception {
        String token = login(ownerA);
        Long other = data.inTx(() -> {
            Employee e = new Employee().displayName("Second").active(true).company(em.getReference(Company.class, a.company())).branch(em.getReference(Branch.class, a.branch()));
            em.persist(e);
            return e.getId();
        });

        String body = bookingBody(a.branch(), other, a.service(), a.customer(), "2030-01-07T12:00:00Z", "2030-01-07T12:30:00Z");

        assertThat(status(as(token, post("/api/bookings").content(body)))).isEqualTo(201);
    }
}
