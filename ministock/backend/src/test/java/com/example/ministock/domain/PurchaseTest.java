package com.example.ministock.domain;

import static com.example.ministock.domain.PurchaseItemTestSamples.*;
import static com.example.ministock.domain.PurchaseTestSamples.*;
import static com.example.ministock.domain.SupplierTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ministock.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PurchaseTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Purchase.class);
        Purchase purchase1 = getPurchaseSample1();
        Purchase purchase2 = new Purchase();
        assertThat(purchase1).isNotEqualTo(purchase2);

        purchase2.setId(purchase1.getId());
        assertThat(purchase1).isEqualTo(purchase2);

        purchase2 = getPurchaseSample2();
        assertThat(purchase1).isNotEqualTo(purchase2);
    }

    @Test
    void supplierTest() {
        Purchase purchase = getPurchaseRandomSampleGenerator();
        Supplier supplierBack = getSupplierRandomSampleGenerator();

        purchase.setSupplier(supplierBack);
        assertThat(purchase.getSupplier()).isEqualTo(supplierBack);

        purchase.supplier(null);
        assertThat(purchase.getSupplier()).isNull();
    }

    @Test
    void itemsTest() {
        Purchase purchase = getPurchaseRandomSampleGenerator();
        PurchaseItem purchaseItemBack = getPurchaseItemRandomSampleGenerator();

        purchase.addItems(purchaseItemBack);
        assertThat(purchase.getItemses()).containsOnly(purchaseItemBack);
        assertThat(purchaseItemBack.getPurchase()).isEqualTo(purchase);

        purchase.removeItems(purchaseItemBack);
        assertThat(purchase.getItemses()).doesNotContain(purchaseItemBack);
        assertThat(purchaseItemBack.getPurchase()).isNull();

        purchase.itemses(new HashSet<>(Set.of(purchaseItemBack)));
        assertThat(purchase.getItemses()).containsOnly(purchaseItemBack);
        assertThat(purchaseItemBack.getPurchase()).isEqualTo(purchase);

        purchase.setItemses(new HashSet<>());
        assertThat(purchase.getItemses()).doesNotContain(purchaseItemBack);
        assertThat(purchaseItemBack.getPurchase()).isNull();
    }
}
