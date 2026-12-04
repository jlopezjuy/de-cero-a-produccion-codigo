package com.example.agendasaas.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

public class MembershipTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Membership getMembershipSample1() {
        return new Membership().id(1L);
    }

    public static Membership getMembershipSample2() {
        return new Membership().id(2L);
    }

    public static Membership getMembershipRandomSampleGenerator() {
        return new Membership().id(longCount.incrementAndGet());
    }
}
