package com.example.ministock.web.rest;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ministock.IntegrationTest;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Who may call what. Sellers sell and look things up; everything that changes the catalogue, the stock or the books is
 * for administrators. Rules run before any controller code, so even an invalid body gets 403, not 400.
 */
@IntegrationTest
@AutoConfigureMockMvc
class AccessRulesIT {

    private static final String ADMIN = "ROLE_ADMIN";
    private static final String SELLER = "ROLE_SELLER";
    private static final String USER = "ROLE_USER";

    @Autowired
    private MockMvc mvc;

    static Stream<String> readableBySellers() {
        return Stream.of("/api/products", "/api/categories", "/api/customers", "/api/sales");
    }

    static Stream<String> adminOnlyReads() {
        return Stream.of("/api/suppliers", "/api/purchases", "/api/purchase-items", "/api/stock-movements", "/api/reports/low-stock");
    }

    @ParameterizedTest
    @MethodSource({ "readableBySellers", "adminOnlyReads" })
    void anonymousCallersAreNotAuthenticated(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @MethodSource("readableBySellers")
    void sellersCanRead(String url) throws Exception {
        mvc.perform(get(url).with(user("a-seller").authorities(() -> SELLER))).andExpect(status().isOk());
    }

    @ParameterizedTest
    @MethodSource("adminOnlyReads")
    void sellersCannotReadTheBooks(String url) throws Exception {
        mvc.perform(get(url).with(user("a-seller").authorities(() -> SELLER))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @MethodSource({ "readableBySellers", "adminOnlyReads" })
    void plainUsersCannotReadAnything(String url) throws Exception {
        mvc.perform(get(url).with(user("a-user").authorities(() -> USER))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @MethodSource({ "readableBySellers", "adminOnlyReads" })
    void administratorsCanReadEverything(String url) throws Exception {
        mvc.perform(get(url).with(user("an-admin").authorities(() -> ADMIN))).andExpect(status().isOk());
    }

    @Test
    void sellersCannotChangeTheCatalogueEvenWithAnInvalidBody() throws Exception {
        var seller = user("a-seller").authorities(() -> SELLER);
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("{}").with(seller)).andExpect(status().isForbidden());
        mvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(seller)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/products/1").contentType("application/merge-patch+json").content("{}").with(seller)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/products/1").with(seller)).andExpect(status().isForbidden());
        mvc.perform(post("/api/purchases/1/receive").with(seller)).andExpect(status().isForbidden());
    }

    @Test
    void theGenericWritesThatBypassTheDomainAreClosedForEveryone() throws Exception {
        for (String role : new String[] { ADMIN, SELLER }) {
            var who = user("someone").authorities(() -> role);
            for (String path : new String[] { "/api/sales", "/api/sale-items", "/api/stock-movements" }) {
                mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{}").with(who)).andExpect(status().isForbidden());
                mvc.perform(put(path + "/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(who)).andExpect(status().isForbidden());
                mvc.perform(patch(path + "/1").contentType("application/merge-patch+json").content("{}").with(who)).andExpect(status().isForbidden());
                mvc.perform(delete(path + "/1").with(who)).andExpect(status().isForbidden());
            }
        }
    }

    @Test
    void checkoutIsForSellersAndAdministratorsOnly() throws Exception {
        String url = "/api/sales/checkout";
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}").with(user("a-user").authorities(() -> USER))).andExpect(status().isForbidden());
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        // An empty body passes the rule and fails validation: 400 proves the caller got in.
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}").with(user("a-seller").authorities(() -> SELLER))).andExpect(status().isBadRequest());
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}").with(user("an-admin").authorities(() -> ADMIN))).andExpect(status().isBadRequest());
    }

    @Test
    void stockAdjustmentsAreForAdministratorsOnly() throws Exception {
        String url = "/api/stock-adjustments";
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}").with(user("a-seller").authorities(() -> SELLER))).andExpect(status().isForbidden());
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
    }
}
