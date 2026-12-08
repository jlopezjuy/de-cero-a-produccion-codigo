package com.example.agendasaas.web.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.agendasaas.IntegrationTest;
import com.example.agendasaas.domain.enumeration.MemberRole;
import com.example.agendasaas.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.ObjectMapper;

/**
 * A signed token is not enough: its company and role must still be true when the request arrives.
 */
@IntegrationTest
@AutoConfigureMockMvc
class TokenRevocationIT {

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

    @Autowired
    private JwtEncoder jwtEncoder;

    private TenantFixtures data;
    private Long companyA;
    private Long companyB;
    private String ownerA;

    @BeforeEach
    void twoCompanies() {
        data = new TenantFixtures(em, transactionManager, users, encoder);
        data.clean();
        companyA = data.company("Company A");
        companyB = data.company("Company B");
        data.world(companyA, "A");
        data.world(companyB, "B");
        ownerA = data.member(companyA, "tn-revoked", MemberRole.OWNER);
    }

    @AfterEach
    void clean() {
        data.clean();
    }

    @Test
    void aTokenStopsWorkingWhenTheMembershipIsDeactivated() throws Exception {
        String token = login(ownerA);
        branches(token).andExpect(status().isOk());

        data.inTx(() -> {
            em.createQuery("update Membership m set m.active = false").executeUpdate();
        });

        branches(token).andExpect(status().isUnauthorized());
    }

    @Test
    void aTokenStopsWorkingWhenTheRoleChanges() throws Exception {
        String token = login(ownerA);

        data.inTx(() -> {
            em.createQuery("update Membership m set m.role = :role").setParameter("role", MemberRole.CUSTOMER).executeUpdate();
        });

        branches(token).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(longs = { 0, -1 })
    void aCompanyThatIsNotARealIdIsRejected(long tenant) throws Exception {
        branches(signed(tenant)).andExpect(status().isUnauthorized());
    }

    @Test
    void aSignedTokenForACompanyWhereTheUserDoesNotWorkIsRejected() throws Exception {
        branches(signed(companyB)).andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions branches(String token) throws Exception {
        return mvc.perform(get("/api/branches").header("Authorization", "Bearer " + token));
    }

    private String login(String user) throws Exception {
        String body = om.writeValueAsString(Map.of("username", user, "password", TenantFixtures.PASSWORD));
        String response = mvc
            .perform(post("/api/authenticate").contentType(MediaType.APPLICATION_JSON).content(body))
            .andReturn()
            .getResponse()
            .getContentAsString();
        return om.readTree(response).get("id_token").asString();
    }

    private String signed(Long tenant) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
            .subject(ownerA)
            .claim("auth", "ROLE_USER ROLE_OWNER")
            .claim("tenant", tenant)
            .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS512).build(), claims)).getTokenValue();
    }
}
