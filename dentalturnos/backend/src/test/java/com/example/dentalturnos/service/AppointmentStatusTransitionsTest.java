package com.example.dentalturnos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * RF6: BOOKED -> CONFIRMED -> COMPLETED | NO_SHOW, and BOOKED | CONFIRMED -> CANCELLED. Anything else is rejected.
 * The expected table is written out here on purpose: it must not be derived from the implementation.
 */
class AppointmentStatusTransitionsTest {

    private static final Set<String> VALID = Set.of(
        "BOOKED>CONFIRMED",
        "CONFIRMED>COMPLETED",
        "CONFIRMED>NO_SHOW",
        "BOOKED>CANCELLED",
        "CONFIRMED>CANCELLED"
    );

    static Stream<Arguments> everyPair() {
        return Stream.of(AppointmentStatus.values()).flatMap(from ->
            Stream.of(AppointmentStatus.values()).map(to -> Arguments.of(from, to, from == to || VALID.contains(from + ">" + to)))
        );
    }

    @ParameterizedTest(name = "{0} -> {1} allowed: {2}")
    @MethodSource("everyPair")
    void allowsExactlyTheTransitionsOfRf6(AppointmentStatus from, AppointmentStatus to, boolean expected) {
        assertThat(AppointmentStatusTransitions.isAllowed(from, to)).isEqualTo(expected);
    }

    @Test
    void theTableCoversEveryPairOfTheEnum() {
        assertThat(everyPair().count()).isEqualTo(AppointmentStatus.values().length * AppointmentStatus.values().length);
        assertThat(VALID).hasSize(5);
    }

    @Test
    void rejectionNamesBothStatuses() {
        assertThatThrownBy(() -> AppointmentStatusTransitions.requireAllowed(AppointmentStatus.CANCELLED, AppointmentStatus.CONFIRMED))
            .isInstanceOf(InvalidStatusTransitionException.class)
            .hasMessage("An appointment cannot change from CANCELLED to CONFIRMED.");
    }
}
