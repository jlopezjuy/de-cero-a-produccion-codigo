package com.example.ministock.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.example.ministock.IntegrationTest;
import com.example.ministock.domain.Sale;
import com.example.ministock.domain.SaleItem;
import com.example.ministock.domain.StockMovement;
import com.example.ministock.domain.enumeration.MovementType;
import com.example.ministock.domain.enumeration.SaleStatus;
import com.example.ministock.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * RF1-RF4, RF7: registering a sale is one transaction that checks stock, creates the sale and its items,
 * decrements the stock and writes the stock movements. Not @Transactional: see {@link StockFixtures}.
 */
@IntegrationTest
@AutoConfigureMockMvc
class CheckoutIT {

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

    @BeforeEach
    void setUp() {
        data = new StockFixtures(em, transactionManager, users);
        data.clean();
        data.user("seller1");
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    private MvcResult checkout(RequestPostProcessor who, String body) throws Exception {
        return mvc.perform(post("/api/sales/checkout").with(who).contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    private static String body(Object... productIdAndQuantity) {
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < productIdAndQuantity.length; i += 2) {
            if (i > 0) items.append(',');
            items
                .append("{\"productId\":")
                .append(productIdAndQuantity[i])
                .append(",\"quantity\":")
                .append(productIdAndQuantity[i + 1])
                .append('}');
        }
        return "{\"paymentMethod\":\"CASH\",\"items\":[" + items + "]}";
    }

    @Test
    void aSaleDecrementsStockAndLeavesOneMovementPerItem() throws Exception {
        Long pen = data.product(10, "2.50");
        Long ruler = data.product(4, "10.00");

        MvcResult result = checkout(seller, body(pen, 3, ruler, 1));

        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        JsonNode sale = om.readTree(result.getResponse().getContentAsString());
        assertThat(sale.get("status").asString()).isEqualTo("COMPLETED");
        assertThat(sale.get("total").decimalValue()).isEqualByComparingTo("17.50");
        assertThat(data.stockOf(pen)).isEqualTo(7);
        assertThat(data.stockOf(ruler)).isEqualTo(3);
        List<StockMovement> movements = data.all(StockMovement.class);
        assertThat(movements).hasSize(2);
        assertThat(movements).allSatisfy(m -> assertThat(m.getType()).isEqualTo(MovementType.SALE));
        assertThat(movements).extracting(StockMovement::getQuantity).containsExactlyInAnyOrder(-3, -1);
        assertThat(movements).extracting(StockMovement::getStockAfter).containsExactlyInAnyOrder(7, 3);
        assertThat(data.creators()).containsOnly("seller1");
    }

    @Test
    void theSellerComesFromTheTokenNotFromTheBody() throws Exception {
        Long pen = data.product(10, "2.50");
        data.user("seller2");

        String forged =
            "{\"paymentMethod\":\"CASH\",\"seller\":{\"login\":\"seller2\"},\"items\":[{\"productId\":" + pen + ",\"quantity\":1}]}";
        MvcResult result = checkout(seller, forged);

        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        JsonNode sale = om.readTree(result.getResponse().getContentAsString());
        assertThat(sale.get("seller").get("login").asString()).isEqualTo("seller1");
    }

    @Test
    void theItemKeepsThePriceOfTheMomentOfTheSale() throws Exception {
        Long pen = data.product(10, "2.50");
        checkout(seller, body(pen, 2));

        data.inTx(() -> em.find(com.example.ministock.domain.Product.class, pen).salePrice(new BigDecimal("9.99")));

        assertThat(data.salePriceOf(pen)).isEqualByComparingTo("9.99");
        assertThat(data.all(SaleItem.class))
            .singleElement()
            .satisfies(i -> assertThat(i.getUnitPrice()).isEqualByComparingTo("2.50"));
    }

    @Test
    void notEnoughStockRejectsTheWholeSaleAndLeavesNothingBehind() throws Exception {
        Long enough = data.product(10, "2.50");
        Long scarce = data.product(1, "10.00");

        MvcResult result = checkout(seller, body(enough, 2, scarce, 5));

        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        assertThat(data.stockOf(enough)).isEqualTo(10);
        assertThat(data.stockOf(scarce)).isEqualTo(1);
        assertThat(data.count(Sale.class)).isZero();
        assertThat(data.count(SaleItem.class)).isZero();
        assertThat(data.count(StockMovement.class)).isZero();
    }

    @Test
    void anInactiveProductCannotBeSold() throws Exception {
        Long pen = data.product(10, "2.50");
        data.deactivate(pen);

        assertThat(checkout(seller, body(pen, 1)).getResponse().getStatus()).isEqualTo(409);
        assertThat(data.stockOf(pen)).isEqualTo(10);
    }

    @Test
    void anUnknownProductOrAnInvalidBodyIsABadRequestAndChangesNothing() throws Exception {
        Long pen = data.product(10, "2.50");

        assertThat(checkout(seller, body(-1L, 1)).getResponse().getStatus()).isEqualTo(404);
        assertThat(checkout(seller, body(pen, 0)).getResponse().getStatus()).isEqualTo(400);
        assertThat(checkout(seller, "{\"paymentMethod\":\"CASH\",\"items\":[]}").getResponse().getStatus()).isEqualTo(400);
        assertThat(data.stockOf(pen)).isEqualTo(10);
        assertThat(data.count(Sale.class)).isZero();
    }

    @Test
    void theSameProductOnTwoLinesCountsOnceAgainstTheStock() throws Exception {
        Long pen = data.product(5, "2.50");

        assertThat(
            checkout(seller, body(pen, 3, pen, 3))
                .getResponse()
                .getStatus()
        ).isEqualTo(409);
        assertThat(data.stockOf(pen)).isEqualTo(5);
        assertThat(
            checkout(seller, body(pen, 2, pen, 3))
                .getResponse()
                .getStatus()
        ).isEqualTo(201);
        assertThat(data.stockOf(pen)).isZero();
    }

    @Test
    void whenManySellersCompeteForTheLastItemExactlyOneSaleIsConfirmed() throws Exception {
        int threads = 8;
        int rounds = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int round = 1; round <= rounds; round++) {
                Long lastOne = data.product(1, "2.50");
                CyclicBarrier startTogether = new CyclicBarrier(threads);
                List<Future<Integer>> responses = new ArrayList<>();
                for (int i = 0; i < threads; i++) {
                    responses.add(
                        pool.submit(() -> {
                            startTogether.await();
                            return checkout(seller, body(lastOne, 1)).getResponse().getStatus();
                        })
                    );
                }
                List<Integer> statuses = new ArrayList<>();
                for (Future<Integer> response : responses) statuses.add(response.get());

                assertThat(statuses).as("round %d: only 201 or 409", round).containsOnly(201, 409);
                assertThat(
                    statuses
                        .stream()
                        .filter(s -> s == 201)
                        .count()
                )
                    .as("round %d: winners", round)
                    .isEqualTo(1);
                assertThat(data.stockOf(lastOne)).as("round %d: final stock", round).isZero();
            }
        } finally {
            pool.shutdownNow();
        }
        assertThat(data.all(Sale.class))
            .hasSize(rounds)
            .allSatisfy(s -> assertThat(s.getStatus()).isEqualTo(SaleStatus.COMPLETED));
        assertThat(data.count(StockMovement.class)).isEqualTo(rounds);
    }

    @Test
    void thePutOfAProductCannotChangeItsStock() throws Exception {
        Long pen = data.product(10, "2.50");
        var admin = user("an-admin").authorities(() -> "ROLE_ADMIN");
        JsonNode current = om.readTree(
            mvc
                .perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/products/{id}", pen).with(admin))
                .andReturn()
                .getResponse()
                .getContentAsString()
        );
        ((tools.jackson.databind.node.ObjectNode) current).put("stock", 999);
        ((tools.jackson.databind.node.ObjectNode) current).put("name", "Renamed");

        int status = mvc
            .perform(
                put("/api/products/{id}", pen).with(admin).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(current))
            )
            .andReturn()
            .getResponse()
            .getStatus();

        assertThat(status).isEqualTo(200);
        assertThat(data.stockOf(pen)).isEqualTo(10);
        assertThat(data.all(com.example.ministock.domain.Product.class))
            .singleElement()
            .satisfies(p -> assertThat(p.getName()).isEqualTo("Renamed"));
    }

    @Test
    void quantitiesThatWouldOverflowAreRejected() throws Exception {
        Long pen = data.product(10, "2.50");

        // MAX + MAX + 3 wraps around to 1 with int arithmetic: it must not become a sale of one unit.
        MvcResult result = checkout(seller, body(pen, Integer.MAX_VALUE, pen, Integer.MAX_VALUE, pen, 3));

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(data.stockOf(pen)).isEqualTo(10);
        assertThat(data.count(Sale.class)).isZero();
    }

    @Test
    void aProductWithHistoryCannotBeDeleted() throws Exception {
        Long pen = data.product(10, "2.50");
        checkout(seller, body(pen, 1));

        MvcResult result = mvc
            .perform(delete("/api/products/{id}", pen).with(user("an-admin").authorities(() -> "ROLE_ADMIN")))
            .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        assertThat(data.count(StockMovement.class)).isEqualTo(1);
        assertThat(data.stockOf(pen)).isEqualTo(9);
    }
}
