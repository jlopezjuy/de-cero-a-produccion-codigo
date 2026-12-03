package com.example.dentalturnos.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class AppointmentTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Appointment getAppointmentSample1() {
        return new Appointment().id(1L).reason("reason1").cancelReason("cancelReason1");
    }

    public static Appointment getAppointmentSample2() {
        return new Appointment().id(2L).reason("reason2").cancelReason("cancelReason2");
    }

    public static Appointment getAppointmentRandomSampleGenerator() {
        return new Appointment()
            .id(longCount.incrementAndGet())
            .reason(UUID.randomUUID().toString())
            .cancelReason(UUID.randomUUID().toString());
    }
}
