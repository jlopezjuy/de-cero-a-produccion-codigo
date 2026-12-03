package com.example.dentalturnos.service;

import java.time.Duration;
import java.time.Instant;

/**
 * Business rule RF5: a patient may cancel only when the appointment starts at least 24 hours from now.
 * Administrators are not bound by it. Time is an argument so the boundary can be tested exactly.
 */
public final class CancellationPolicy {

    public static final Duration MIN_NOTICE = Duration.ofHours(24);

    private CancellationPolicy() {}

    public static void requirePatientMayCancel(Instant startAt, Instant now) {
        if (startAt.isBefore(now.plus(MIN_NOTICE))) {
            throw new CancellationTooLateException();
        }
    }
}
