package com.example.agendasaas.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class EmployeeTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Employee getEmployeeSample1() {
        return new Employee().id(1L).displayName("displayName1");
    }

    public static Employee getEmployeeSample2() {
        return new Employee().id(2L).displayName("displayName2");
    }

    public static Employee getEmployeeRandomSampleGenerator() {
        return new Employee().id(longCount.incrementAndGet()).displayName(UUID.randomUUID().toString());
    }
}
