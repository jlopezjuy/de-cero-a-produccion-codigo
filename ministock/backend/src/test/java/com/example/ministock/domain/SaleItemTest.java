package com.example.ministock.domain;

import static com.example.ministock.domain.ProductTestSamples.*;
import static com.example.ministock.domain.SaleItemTestSamples.*;
import static com.example.ministock.domain.SaleTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ministock.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class SaleItemTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(SaleItem.class);
        SaleItem saleItem1 = getSaleItemSample1();
        SaleItem saleItem2 = new SaleItem();
        assertThat(saleItem1).isNotEqualTo(saleItem2);

        saleItem2.setId(saleItem1.getId());
        assertThat(saleItem1).isEqualTo(saleItem2);

        saleItem2 = getSaleItemSample2();
        assertThat(saleItem1).isNotEqualTo(saleItem2);
    }

    @Test
    void saleTest() {
        SaleItem saleItem = getSaleItemRandomSampleGenerator();
        Sale saleBack = getSaleRandomSampleGenerator();

        saleItem.setSale(saleBack);
        assertThat(saleItem.getSale()).isEqualTo(saleBack);

        saleItem.sale(null);
        assertThat(saleItem.getSale()).isNull();
    }

    @Test
    void productTest() {
        SaleItem saleItem = getSaleItemRandomSampleGenerator();
        Product productBack = getProductRandomSampleGenerator();

        saleItem.setProduct(productBack);
        assertThat(saleItem.getProduct()).isEqualTo(productBack);

        saleItem.product(null);
        assertThat(saleItem.getProduct()).isNull();
    }
}
