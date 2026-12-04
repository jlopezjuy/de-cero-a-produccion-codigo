package com.example.agendasaas.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class CompanyTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Company getCompanySample1() {
        return new Company().id(1L).name("name1").slug("slug1").timezone("timezone1");
    }

    public static Company getCompanySample2() {
        return new Company().id(2L).name("name2").slug("slug2").timezone("timezone2");
    }

    public static Company getCompanyRandomSampleGenerator() {
        return new Company()
            .id(longCount.incrementAndGet())
            .name(UUID.randomUUID().toString())
            .slug(UUID.randomUUID().toString())
            .timezone(UUID.randomUUID().toString());
    }
}
