package com.example.ministock.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class SaleItemTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static SaleItem getSaleItemSample1() {
        return new SaleItem().id(1L).quantity(1);
    }

    public static SaleItem getSaleItemSample2() {
        return new SaleItem().id(2L).quantity(2);
    }

    public static SaleItem getSaleItemRandomSampleGenerator() {
        return new SaleItem().id(longCount.incrementAndGet()).quantity(intCount.incrementAndGet());
    }
}
