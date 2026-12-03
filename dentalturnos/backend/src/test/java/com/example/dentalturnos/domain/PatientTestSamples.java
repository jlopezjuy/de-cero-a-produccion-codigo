package com.example.dentalturnos.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class PatientTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Patient getPatientSample1() {
        return new Patient()
            .id(1L)
            .firstName("firstName1")
            .lastName("lastName1")
            .documentNumber("documentNumber1")
            .email("email1")
            .phone("phone1");
    }

    public static Patient getPatientSample2() {
        return new Patient()
            .id(2L)
            .firstName("firstName2")
            .lastName("lastName2")
            .documentNumber("documentNumber2")
            .email("email2")
            .phone("phone2");
    }

    public static Patient getPatientRandomSampleGenerator() {
        return new Patient()
            .id(longCount.incrementAndGet())
            .firstName(UUID.randomUUID().toString())
            .lastName(UUID.randomUUID().toString())
            .documentNumber(UUID.randomUUID().toString())
            .email(UUID.randomUUID().toString())
            .phone(UUID.randomUUID().toString());
    }
}
