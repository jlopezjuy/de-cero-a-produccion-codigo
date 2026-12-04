package com.example.ministock.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.ministock.IntegrationTest;
import com.example.ministock.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * CU6, CU7: the two reports. Low stock means strictly below the product's minimum; cancelled sales do not count.
 */
@IntegrationTest
@AutoConfigureMockMvc
class ReportsIT {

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

    private StockFixtures data;
    private final RequestPostProcessor seller = user("seller1").authorities(() -> "ROLE_SELLER");
    private final RequestPostProcessor cashier = user("cashier2").authorities(() -> "ROLE_SELLER");
    private final RequestPostProcessor admin = user("an-admin").authorities(() -> "ROLE_ADMIN");

    @BeforeEach
    void setUp() {
        data = new StockFixtures(em, transactionManager, users);
        data.clean();
        data.user("seller1");
        data.user("cashier2");
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    private Long sell(RequestPostProcessor who, Long productId, int quantity, String payment) throws Exception {
        String body = "{\"paymentMethod\":\"" + payment + "\",\"items\":[{\"productId\":" + productId + ",\"quantity\":" + quantity + "}]}";
        String json = mvc
            .perform(post("/api/sales/checkout").with(who).contentType(MediaType.APPLICATION_JSON).content(body))
            .andReturn()
            .getResponse()
            .getContentAsString();
        return om.readTree(json).get("id").asLong();
    }

    private JsonNode getJson(String url) throws Exception {
        return om.readTree(mvc.perform(get(url).with(admin)).andReturn().getResponse().getContentAsString());
    }

    @Test
    void lowStockListsActiveProductsStrictlyBelowTheirMinimum() throws Exception {
        Long below = data.product(4, "1.00"); // minimum is 5
        Long atMinimum = data.product(5, "1.00");
        Long plenty = data.product(50, "1.00");
        Long inactive = data.product(0, "1.00");
        data.deactivate(inactive);

        JsonNode report = getJson("/api/reports/low-stock");

        assertThat(report.isArray()).isTrue();
        assertThat(report.valueStream().map(p -> p.get("id").asLong())).containsExactly(below);
        assertThat(atMinimum).isNotNull();
        assertThat(plenty).isNotNull();
        assertThat(report.get(0).get("stock").asInt()).isEqualTo(4);
        assertThat(report.get(0).get("minStock").asInt()).isEqualTo(5);
    }

    @Test
    void theSalesReportTotalsByPaymentMethodAndSellerAndIgnoresCancelledSales() throws Exception {
        Long pen = data.product(100, "10.00");
        sell(seller, pen, 2, "CASH"); // 20
        sell(seller, pen, 1, "DEBIT_CARD"); // 10
        sell(cashier, pen, 3, "CASH"); // 30
        Long cancelled = sell(cashier, pen, 5, "CASH"); // 50, then cancelled
        mvc.perform(post("/api/sales/{id}/cancel", cancelled).with(admin)).andReturn();
        String from = Instant.now().minus(1, ChronoUnit.DAYS).toString();
        String to = Instant.now().plus(1, ChronoUnit.DAYS).toString();

        JsonNode report = getJson("/api/reports/sales?from=" + from + "&to=" + to);

        assertThat(report.get("count").asInt()).isEqualTo(3);
        assertThat(report.get("total").decimalValue()).isEqualByComparingTo("60.00");
        JsonNode byPayment = report.get("byPaymentMethod");
        assertThat(byPayment).hasSize(2);
        assertThat(totalOf(byPayment, "paymentMethod", "CASH")).isEqualByComparingTo("50.00");
        assertThat(totalOf(byPayment, "paymentMethod", "DEBIT_CARD")).isEqualByComparingTo("10.00");
        JsonNode bySeller = report.get("bySeller");
        assertThat(totalOf(bySeller, "seller", "seller1")).isEqualByComparingTo("30.00");
        assertThat(totalOf(bySeller, "seller", "cashier2")).isEqualByComparingTo("30.00");
    }

    @Test
    void salesOutsideThePeriodAreNotCounted() throws Exception {
        Long pen = data.product(100, "10.00");
        sell(seller, pen, 2, "CASH");
        String from = Instant.now().minus(10, ChronoUnit.DAYS).toString();
        String to = Instant.now().minus(5, ChronoUnit.DAYS).toString();

        JsonNode report = getJson("/api/reports/sales?from=" + from + "&to=" + to);

        assertThat(report.get("count").asInt()).isZero();
        assertThat(report.get("total").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void theSalesReportNeedsAValidPeriod() throws Exception {
        int missing = mvc.perform(get("/api/reports/sales").with(admin)).andReturn().getResponse().getStatus();
        int backwards = mvc
            .perform(get("/api/reports/sales?from=2027-02-01T00:00:00Z&to=2027-01-01T00:00:00Z").with(admin))
            .andReturn()
            .getResponse()
            .getStatus();

        assertThat(missing).isEqualTo(400);
        assertThat(backwards).isEqualTo(400);
    }

    @Test
    void sellersCannotReadReports() throws Exception {
        assertThat(mvc.perform(get("/api/reports/low-stock").with(seller)).andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(mvc.perform(get("/api/reports/sales?from=2027-01-01T00:00:00Z&to=2027-02-01T00:00:00Z").with(seller)).andReturn().getResponse().getStatus())
            .isEqualTo(403);
    }

    private static java.math.BigDecimal totalOf(JsonNode rows, String keyField, String key) {
        for (JsonNode row : rows) {
            if (row.get(keyField).asString().equals(key)) return row.get("total").decimalValue();
        }
        throw new AssertionError("no row for " + key);
    }
}
