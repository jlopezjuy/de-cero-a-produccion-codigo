package com.example.ministock.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.example.ministock.IntegrationTest;
import com.example.ministock.domain.Product;
import com.example.ministock.domain.Purchase;
import com.example.ministock.domain.PurchaseItem;
import com.example.ministock.domain.Sale;
import com.example.ministock.domain.StockMovement;
import com.example.ministock.domain.Supplier;
import com.example.ministock.domain.enumeration.MovementType;
import com.example.ministock.domain.enumeration.PurchaseStatus;
import com.example.ministock.domain.enumeration.SaleStatus;
import com.example.ministock.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
 * RF2, RF5, RF6, CU3-CU5: cancelling a sale, receiving a purchase and adjusting stock. Every stock change leaves a movement.
 */
@IntegrationTest
@AutoConfigureMockMvc
class StockOperationsIT {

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
    private final RequestPostProcessor admin = user("an-admin").authorities(() -> "ROLE_ADMIN");

    @BeforeEach
    void setUp() {
        data = new StockFixtures(em, transactionManager, users);
        data.clean();
        data.user("seller1");
        data.user("an-admin");
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    private int status(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andReturn().getResponse().getStatus();
    }

    private Long sell(Long productId, int quantity) throws Exception {
        String body = "{\"paymentMethod\":\"CASH\",\"items\":[{\"productId\":" + productId + ",\"quantity\":" + quantity + "}]}";
        String json = mvc
            .perform(post("/api/sales/checkout").with(seller).contentType(MediaType.APPLICATION_JSON).content(body))
            .andReturn()
            .getResponse()
            .getContentAsString();
        return om.readTree(json).get("id").asLong();
    }

    private Long draftPurchase(Long productId, int quantity) {
        return data.inTx(() -> {
            Supplier supplier = new Supplier().name("Supplier").taxId("TAX-" + System.nanoTime() % 1000000);
            em.persist(supplier);
            Purchase purchase = new Purchase()
                .orderedAt(Instant.now())
                .status(PurchaseStatus.DRAFT)
                .total(new BigDecimal("100.00"))
                .supplier(supplier);
            em.persist(purchase);
            em.persist(new PurchaseItem().quantity(quantity).unitCost(new BigDecimal("1.00")).purchase(purchase).product(em.find(Product.class, productId)));
            return purchase.getId();
        });
    }

    // RF5

    @Test
    void cancellingASaleGivesTheStockBackAndRecordsASaleCancellationMovement() throws Exception {
        Long pen = data.product(10, "2.50");
        Long saleId = sell(pen, 4);
        assertThat(data.stockOf(pen)).isEqualTo(6);

        assertThat(status(post("/api/sales/{id}/cancel", saleId).with(admin))).isEqualTo(200);

        assertThat(data.stockOf(pen)).isEqualTo(10);
        assertThat(data.all(Sale.class)).singleElement().satisfies(s -> assertThat(s.getStatus()).isEqualTo(SaleStatus.CANCELLED));
        List<StockMovement> movements = data.all(StockMovement.class);
        assertThat(movements).extracting(StockMovement::getType).containsExactly(MovementType.SALE, MovementType.SALE_CANCELLATION);
        assertThat(movements.get(1).getQuantity()).isEqualTo(4);
        assertThat(movements.get(1).getStockAfter()).isEqualTo(10);
        assertThat(data.creators()).containsExactly("seller1", "an-admin");
    }

    @Test
    void aSellerCannotCancelASale() throws Exception {
        Long pen = data.product(10, "2.50");
        Long saleId = sell(pen, 1);

        assertThat(status(post("/api/sales/{id}/cancel", saleId).with(seller))).isEqualTo(403);
        assertThat(data.stockOf(pen)).isEqualTo(9);
    }

    @Test
    void aSaleCanBeCancelledOnlyOnce() throws Exception {
        Long pen = data.product(10, "2.50");
        Long saleId = sell(pen, 4);

        assertThat(status(post("/api/sales/{id}/cancel", saleId).with(admin))).isEqualTo(200);
        assertThat(status(post("/api/sales/{id}/cancel", saleId).with(admin))).isEqualTo(409);
        assertThat(data.stockOf(pen)).isEqualTo(10);
        assertThat(data.count(StockMovement.class)).isEqualTo(2);
    }

    @Test
    void cancellingAnUnknownSaleIsNotFound() throws Exception {
        assertThat(status(post("/api/sales/{id}/cancel", 987654L).with(admin))).isEqualTo(404);
    }

    // RF6

    @Test
    void receivingAPurchaseAddsTheStockAndMarksItReceived() throws Exception {
        Long pen = data.product(10, "2.50");
        Long purchaseId = draftPurchase(pen, 25);

        assertThat(status(post("/api/purchases/{id}/receive", purchaseId).with(admin))).isEqualTo(200);

        assertThat(data.stockOf(pen)).isEqualTo(35);
        Purchase purchase = data.all(Purchase.class).getFirst();
        assertThat(purchase.getStatus()).isEqualTo(PurchaseStatus.RECEIVED);
        assertThat(purchase.getReceivedAt()).isNotNull();
        assertThat(data.all(StockMovement.class)).singleElement().satisfies(m -> {
            assertThat(m.getType()).isEqualTo(MovementType.PURCHASE);
            assertThat(m.getQuantity()).isEqualTo(25);
            assertThat(m.getStockAfter()).isEqualTo(35);
        });
    }

    @Test
    void aPurchaseCanBeReceivedOnlyOnce() throws Exception {
        Long pen = data.product(10, "2.50");
        Long purchaseId = draftPurchase(pen, 25);

        assertThat(status(post("/api/purchases/{id}/receive", purchaseId).with(admin))).isEqualTo(200);
        assertThat(status(post("/api/purchases/{id}/receive", purchaseId).with(admin))).isEqualTo(409);
        assertThat(data.stockOf(pen)).isEqualTo(35);
    }

    @Test
    void aReceivedPurchaseCannotBeEdited() throws Exception {
        Long pen = data.product(10, "2.50");
        Long purchaseId = draftPurchase(pen, 25);
        status(post("/api/purchases/{id}/receive", purchaseId).with(admin));

        String json = mvc
            .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/purchases/{id}", purchaseId).with(admin))
            .andReturn()
            .getResponse()
            .getContentAsString();
        JsonNode purchase = om.readTree(json);
        ((tools.jackson.databind.node.ObjectNode) purchase).put("total", new BigDecimal("1.00"));

        assertThat(status(put("/api/purchases/{id}", purchaseId).with(admin).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(purchase))))
            .isEqualTo(409);
        assertThat(data.all(Purchase.class).getFirst().getTotal()).isEqualByComparingTo("100.00");
    }

    // CU5

    private int adjust(RequestPostProcessor who, Long productId, Integer quantity, String reason) throws Exception {
        String body =
            "{\"productId\":" + productId + (quantity == null ? "" : ",\"quantity\":" + quantity) + (reason == null ? "" : ",\"reason\":\"" + reason + "\"") + "}";
        return status(post("/api/stock-adjustments").with(who).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void anAdjustmentChangesTheStockAndRecordsWhy() throws Exception {
        Long pen = data.product(10, "2.50");

        assertThat(adjust(admin, pen, -3, "Broken boxes")).isEqualTo(201);
        assertThat(adjust(admin, pen, 5, "Stock count")).isEqualTo(201);

        assertThat(data.stockOf(pen)).isEqualTo(12);
        List<StockMovement> movements = data.all(StockMovement.class);
        assertThat(movements).extracting(StockMovement::getType).containsOnly(MovementType.ADJUSTMENT);
        assertThat(movements).extracting(StockMovement::getNote).containsExactly("Broken boxes", "Stock count");
        assertThat(movements).extracting(StockMovement::getStockAfter).containsExactly(7, 12);
    }

    @Test
    void anAdjustmentCannotTakeTheStockBelowZero() throws Exception {
        Long pen = data.product(2, "2.50");

        assertThat(adjust(admin, pen, -3, "Lost")).isEqualTo(409);
        assertThat(data.stockOf(pen)).isEqualTo(2);
        assertThat(data.count(StockMovement.class)).isZero();
    }

    @Test
    void anAdjustmentNeedsAReasonAndAQuantityThatChangesSomething() throws Exception {
        Long pen = data.product(10, "2.50");

        assertThat(adjust(admin, pen, 1, null)).isEqualTo(400);
        assertThat(adjust(admin, pen, 1, " ")).isEqualTo(400);
        assertThat(adjust(admin, pen, 0, "Nothing")).isEqualTo(400);
        assertThat(adjust(admin, pen, null, "Missing")).isEqualTo(400);
        assertThat(data.stockOf(pen)).isEqualTo(10);
    }

    @Test
    void aSellerCannotAdjustStock() throws Exception {
        Long pen = data.product(10, "2.50");

        assertThat(adjust(seller, pen, 5, "Free stock")).isEqualTo(403);
        assertThat(data.stockOf(pen)).isEqualTo(10);
    }
}
