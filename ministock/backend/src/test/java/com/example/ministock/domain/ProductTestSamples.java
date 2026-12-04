package com.example.ministock.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class ProductTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static Product getProductSample1() {
        return new Product().id(1L).sku("sku1").barcode("barcode1").name("name1").description("description1").stock(1).minStock(1);
    }

    public static Product getProductSample2() {
        return new Product().id(2L).sku("sku2").barcode("barcode2").name("name2").description("description2").stock(2).minStock(2);
    }

    public static Product getProductRandomSampleGenerator() {
        return new Product()
            .id(longCount.incrementAndGet())
            .sku(UUID.randomUUID().toString())
            .barcode(UUID.randomUUID().toString())
            .name(UUID.randomUUID().toString())
            .description(UUID.randomUUID().toString())
            .stock(intCount.incrementAndGet())
            .minStock(intCount.incrementAndGet());
    }
}
