package com.example.ministock.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class CustomerTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Customer getCustomerSample1() {
        return new Customer().id(1L).name("name1").documentNumber("documentNumber1").email("email1").phone("phone1");
    }

    public static Customer getCustomerSample2() {
        return new Customer().id(2L).name("name2").documentNumber("documentNumber2").email("email2").phone("phone2");
    }

    public static Customer getCustomerRandomSampleGenerator() {
        return new Customer()
            .id(longCount.incrementAndGet())
            .name(UUID.randomUUID().toString())
            .documentNumber(UUID.randomUUID().toString())
            .email(UUID.randomUUID().toString())
            .phone(UUID.randomUUID().toString());
    }
}
