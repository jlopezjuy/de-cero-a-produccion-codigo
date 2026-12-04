package com.example.ministock.service.mapper;

import static com.example.ministock.domain.PurchaseItemAsserts.*;
import static com.example.ministock.domain.PurchaseItemTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PurchaseItemMapperTest {

    private PurchaseItemMapper purchaseItemMapper;

    @BeforeEach
    void setUp() {
        purchaseItemMapper = new PurchaseItemMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getPurchaseItemSample1();
        var actual = purchaseItemMapper.toEntity(purchaseItemMapper.toDto(expected));
        assertPurchaseItemAllPropertiesEquals(expected, actual);
    }
}
