package com.example.ministock.domain;

import static com.example.ministock.domain.ProductTestSamples.*;
import static com.example.ministock.domain.StockMovementTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ministock.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class StockMovementTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(StockMovement.class);
        StockMovement stockMovement1 = getStockMovementSample1();
        StockMovement stockMovement2 = new StockMovement();
        assertThat(stockMovement1).isNotEqualTo(stockMovement2);

        stockMovement2.setId(stockMovement1.getId());
        assertThat(stockMovement1).isEqualTo(stockMovement2);

        stockMovement2 = getStockMovementSample2();
        assertThat(stockMovement1).isNotEqualTo(stockMovement2);
    }

    @Test
    void productTest() {
        StockMovement stockMovement = getStockMovementRandomSampleGenerator();
        Product productBack = getProductRandomSampleGenerator();

        stockMovement.setProduct(productBack);
        assertThat(stockMovement.getProduct()).isEqualTo(productBack);

        stockMovement.product(null);
        assertThat(stockMovement.getProduct()).isNull();
    }
}
