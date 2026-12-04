package com.example.ministock.domain;

import static com.example.ministock.domain.CustomerTestSamples.*;
import static com.example.ministock.domain.SaleItemTestSamples.*;
import static com.example.ministock.domain.SaleTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ministock.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SaleTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Sale.class);
        Sale sale1 = getSaleSample1();
        Sale sale2 = new Sale();
        assertThat(sale1).isNotEqualTo(sale2);

        sale2.setId(sale1.getId());
        assertThat(sale1).isEqualTo(sale2);

        sale2 = getSaleSample2();
        assertThat(sale1).isNotEqualTo(sale2);
    }

    @Test
    void customerTest() {
        Sale sale = getSaleRandomSampleGenerator();
        Customer customerBack = getCustomerRandomSampleGenerator();

        sale.setCustomer(customerBack);
        assertThat(sale.getCustomer()).isEqualTo(customerBack);

        sale.customer(null);
        assertThat(sale.getCustomer()).isNull();
    }

    @Test
    void itemsTest() {
        Sale sale = getSaleRandomSampleGenerator();
        SaleItem saleItemBack = getSaleItemRandomSampleGenerator();

        sale.addItems(saleItemBack);
        assertThat(sale.getItemses()).containsOnly(saleItemBack);
        assertThat(saleItemBack.getSale()).isEqualTo(sale);

        sale.removeItems(saleItemBack);
        assertThat(sale.getItemses()).doesNotContain(saleItemBack);
        assertThat(saleItemBack.getSale()).isNull();

        sale.itemses(new HashSet<>(Set.of(saleItemBack)));
        assertThat(sale.getItemses()).containsOnly(saleItemBack);
        assertThat(saleItemBack.getSale()).isEqualTo(sale);

        sale.setItemses(new HashSet<>());
        assertThat(sale.getItemses()).doesNotContain(saleItemBack);
        assertThat(saleItemBack.getSale()).isNull();
    }
}
