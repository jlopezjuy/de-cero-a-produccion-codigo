package com.example.dentalturnos.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class LoginThrottleTest {

    private Instant now = Instant.parse("2026-12-08T10:00:00Z");

    private final Clock clock = new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    };

    private final LoginThrottle throttle = new LoginThrottle(clock);

    private void fail(String login, String address, int times) {
        for (int i = 0; i < times; i++) {
            assertThat(throttle.tryAttempt(login, address)).isTrue();
        }
    }

    @Test
    void theSixthAttemptOnAnAccountFromOneAddressIsRefused() {
        fail("ana", "1.1.1.1", 5);

        assertThat(throttle.tryAttempt("ana", "1.1.1.1")).isFalse();
        assertThat(throttle.tryAttempt("ANA", "1.1.1.1")).isFalse();
    }

    @Test
    void anAttackerDoesNotLockTheOwnerOut() {
        fail("ana", "1.1.1.1", 5);

        assertThat(throttle.tryAttempt("ana", "2.2.2.2")).isTrue();
    }

    @Test
    void oneAddressCannotTryManyAccounts() {
        for (int i = 0; i < 20; i++) {
            fail("user" + i, "1.1.1.1", 1);
        }

        assertThat(throttle.tryAttempt("another", "1.1.1.1")).isFalse();
    }

    @Test
    void signingInClearsTheCountOfThatAccount() {
        fail("ana", "1.1.1.1", 5);
        throttle.succeeded("ana", "1.1.1.1");

        assertThat(throttle.tryAttempt("ana", "1.1.1.1")).isTrue();
    }

    @Test
    void theBlockEndsAfterFifteenMinutes() {
        fail("ana", "1.1.1.1", 5);
        now = now.plus(Duration.ofMinutes(15));

        assertThat(throttle.tryAttempt("ana", "1.1.1.1")).isTrue();
    }

    @Test
    void simultaneousAttemptsDoNotSlipThrough() throws InterruptedException {
        var allowed = new AtomicInteger();
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(16)) {
            for (int i = 0; i < 200; i++) {
                pool.submit(() -> {
                    start.await();
                    if (throttle.tryAttempt("ana", "1.1.1.1")) {
                        allowed.incrementAndGet();
                    }
                    return null;
                });
            }
            start.countDown();
        }

        assertThat(allowed.get()).isEqualTo(5);
    }
}
