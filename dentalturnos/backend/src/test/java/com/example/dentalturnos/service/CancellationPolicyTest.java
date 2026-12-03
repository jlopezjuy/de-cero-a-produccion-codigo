package com.example.dentalturnos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/**
 * RF5: a patient may cancel only when the appointment starts at least 24 hours from now.
 * Time is passed in, so the boundary is tested exactly.
 */
class CancellationPolicyTest {

    private static final Instant NOW = Instant.parse("2027-06-01T12:00:00Z");

    @Test
    void theNoticeIsTwentyFourHours() {
        assertThat(CancellationPolicy.MIN_NOTICE).isEqualTo(Duration.ofHours(24));
    }

    @Test
    void exactlyTwentyFourHoursAheadIsAllowed() {
        assertThatCode(() -> CancellationPolicy.requirePatientMayCancel(NOW.plus(Duration.ofHours(24)), NOW)).doesNotThrowAnyException();
    }

    @Test
    void oneSecondInsideTheWindowIsRejected() {
        Instant startAt = NOW.plus(Duration.ofHours(24)).minusSeconds(1);

        assertThatThrownBy(() -> CancellationPolicy.requirePatientMayCancel(startAt, NOW)).isInstanceOf(CancellationTooLateException.class);
    }

    @Test
    void anAppointmentAlreadyUnderwayIsRejected() {
        assertThatThrownBy(() -> CancellationPolicy.requirePatientMayCancel(NOW.minusSeconds(60), NOW)).isInstanceOf(
            CancellationTooLateException.class
        );
    }

    @Test
    void farAheadIsAllowed() {
        assertThatCode(() -> CancellationPolicy.requirePatientMayCancel(NOW.plus(Duration.ofDays(30)), NOW)).doesNotThrowAnyException();
    }
}
