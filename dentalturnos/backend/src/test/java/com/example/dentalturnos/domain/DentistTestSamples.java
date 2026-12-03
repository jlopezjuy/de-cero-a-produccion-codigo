package com.example.dentalturnos.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class DentistTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Dentist getDentistSample1() {
        return new Dentist().id(1L).firstName("firstName1").lastName("lastName1").licenseNumber("licenseNumber1");
    }

    public static Dentist getDentistSample2() {
        return new Dentist().id(2L).firstName("firstName2").lastName("lastName2").licenseNumber("licenseNumber2");
    }

    public static Dentist getDentistRandomSampleGenerator() {
        return new Dentist()
            .id(longCount.incrementAndGet())
            .firstName(UUID.randomUUID().toString())
            .lastName(UUID.randomUUID().toString())
            .licenseNumber(UUID.randomUUID().toString());
    }
}
