package com.example.dentalturnos.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class AvailabilitySlotTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static AvailabilitySlot getAvailabilitySlotSample1() {
        return new AvailabilitySlot().id(1L).slotMinutes(1);
    }

    public static AvailabilitySlot getAvailabilitySlotSample2() {
        return new AvailabilitySlot().id(2L).slotMinutes(2);
    }

    public static AvailabilitySlot getAvailabilitySlotRandomSampleGenerator() {
        return new AvailabilitySlot().id(longCount.incrementAndGet()).slotMinutes(intCount.incrementAndGet());
    }
}
