package com.example.agendasaas.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.agendasaas.IntegrationTest;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * "Marca por empresa": every member reads the brand of their own company; only the owner changes it, and an unreadable colour is refused.
 * Not @Transactional: see {@link TenantFixtures}.
 */
@IntegrationTest
@AutoConfigureMockMvc
class MyCompanyIT {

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

    @BeforeEach
    void setUp() {
        data = new TenantFixtures(em, transactionManager, users, encoder);
        data.clean();
        companyA = data.company("Barber A");
        companyB = data.company("Studio B");
        data.member(companyA, "tn-owner-a", MemberRole.OWNER);
        data.member(companyA, "tn-staff-a", MemberRole.STAFF);
        data.member(companyB, "tn-owner-b", MemberRole.OWNER);
        data.loner("tn-loner");
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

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

    private String brandOf(Long companyId) {
        return data.inTx(() -> em.createQuery("select c.brandColor from Company c where c.id = :id", String.class).setParameter("id", companyId).getSingleResult());
    }

    private void setBrand(String token, String color, int radius) throws Exception {
        assertThat(status(as(token, put("/api/my-company/brand").content("{\"brandColor\":\"" + color + "\",\"radiusPx\":" + radius + "}")))).isEqualTo(200);
    }

    @Test
    void aMemberReadsTheirOwnCompanyWithTheDefaultBrandWhenNoneIsSet() throws Exception {
        JsonNode company = om.readTree(mvc.perform(as(login("tn-staff-a"), get("/api/my-company"))).andReturn().getResponse().getContentAsString());

        assertThat(company.get("name").asString()).isEqualTo("Barber A");
        assertThat(company.get("id").asLong()).isEqualTo(companyA);
        assertThat(company.get("brandColor").asString()).isEqualTo("#3A5BA0");
        assertThat(company.get("radiusPx").asInt()).isEqualTo(8);
    }

    @Test
    void theOwnerChangesTheBrandAndEveryoneInTheCompanyThenSeesIt() throws Exception {
        setBrand(login("tn-owner-a"), "#0B6E4F", 4);

        JsonNode company = om.readTree(mvc.perform(as(login("tn-staff-a"), get("/api/my-company"))).andReturn().getResponse().getContentAsString());
        assertThat(company.get("brandColor").asString()).isEqualTo("#0B6E4F");
        assertThat(company.get("radiusPx").asInt()).isEqualTo(4);
        // The other company is untouched.
        JsonNode other = om.readTree(mvc.perform(as(login("tn-owner-b"), get("/api/my-company"))).andReturn().getResponse().getContentAsString());
        assertThat(other.get("brandColor").asString()).isEqualTo("#3A5BA0");
    }

    @Test
    void anUnreadableColourOrRadiusIsRefusedAndNothingChanges() throws Exception {
        String token = login("tn-owner-a");

        assertThat(status(as(token, put("/api/my-company/brand").content("{\"brandColor\":\"#FFD166\",\"radiusPx\":8}")))).isEqualTo(400);
        assertThat(status(as(token, put("/api/my-company/brand").content("{\"brandColor\":\"yellow\",\"radiusPx\":8}")))).isEqualTo(400);
        assertThat(status(as(token, put("/api/my-company/brand").content("{\"brandColor\":\"#3A5BA0\",\"radiusPx\":40}")))).isEqualTo(400);

        JsonNode company = om.readTree(mvc.perform(as(token, get("/api/my-company"))).andReturn().getResponse().getContentAsString());
        assertThat(company.get("brandColor").asString()).isEqualTo("#3A5BA0");
    }

    @Test
    void onlyTheOwnerChangesTheBrand() throws Exception {
        assertThat(status(as(login("tn-staff-a"), put("/api/my-company/brand").content("{\"brandColor\":\"#0B6E4F\",\"radiusPx\":8}")))).isEqualTo(403);
        assertThat(brandOf(companyA)).isNull();
    }

    @Test
    void aUserWithoutACompanyHasNoCompanyToRead() throws Exception {
        assertThat(status(as(login("tn-loner"), get("/api/my-company")))).isIn(403, 404);
        assertThat(status(as(login("tn-loner"), put("/api/my-company/brand").content("{\"brandColor\":\"#0B6E4F\",\"radiusPx\":8}")))).isEqualTo(403);
    }

    @Test
    void aBodyNamingAnotherCompanyIsIgnoredBecauseTheCompanyComesFromTheToken() throws Exception {
        // The brand of a company is changed by its owner, or by the administrator through /api/companies (RF4), never by a body naming another company.
        String token = login("tn-owner-a");
        assertThat(status(as(token, put("/api/my-company/brand").content("{\"brandColor\":\"#0B6E4F\",\"radiusPx\":8,\"id\":" + companyB + "}")))).isEqualTo(200);

        // Read with a query, not em.find: the second-level cache may still hold the row as it was before the update.
        String fromDb = data.inTx(() -> em.createQuery("select c.brandColor from Company c where c.id = :id", String.class).setParameter("id", companyA).getSingleResult());
        String other = data.inTx(() -> em.createQuery("select c.brandColor from Company c where c.id = :id", String.class).setParameter("id", companyB).getSingleResult());
        assertThat(fromDb).isEqualTo("#0B6E4F");
        assertThat(other).isNull();
    }
}
