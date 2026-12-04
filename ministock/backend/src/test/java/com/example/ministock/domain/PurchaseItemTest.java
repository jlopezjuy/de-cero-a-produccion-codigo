package com.example.ministock.domain;

import static com.example.ministock.domain.ProductTestSamples.*;
import static com.example.ministock.domain.PurchaseItemTestSamples.*;
import static com.example.ministock.domain.PurchaseTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ministock.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class PurchaseItemTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(PurchaseItem.class);
        PurchaseItem purchaseItem1 = getPurchaseItemSample1();
        PurchaseItem purchaseItem2 = new PurchaseItem();
        assertThat(purchaseItem1).isNotEqualTo(purchaseItem2);

        purchaseItem2.setId(purchaseItem1.getId());
        assertThat(purchaseItem1).isEqualTo(purchaseItem2);

        purchaseItem2 = getPurchaseItemSample2();
        assertThat(purchaseItem1).isNotEqualTo(purchaseItem2);
    }

    @Test
    void purchaseTest() {
        PurchaseItem purchaseItem = getPurchaseItemRandomSampleGenerator();
        Purchase purchaseBack = getPurchaseRandomSampleGenerator();

        purchaseItem.setPurchase(purchaseBack);
        assertThat(purchaseItem.getPurchase()).isEqualTo(purchaseBack);

        purchaseItem.purchase(null);
        assertThat(purchaseItem.getPurchase()).isNull();
    }

    @Test
    void productTest() {
        PurchaseItem purchaseItem = getPurchaseItemRandomSampleGenerator();
        Product productBack = getProductRandomSampleGenerator();

        purchaseItem.setProduct(productBack);
        assertThat(purchaseItem.getProduct()).isEqualTo(productBack);

        purchaseItem.product(null);
        assertThat(purchaseItem.getProduct()).isNull();
    }
}
