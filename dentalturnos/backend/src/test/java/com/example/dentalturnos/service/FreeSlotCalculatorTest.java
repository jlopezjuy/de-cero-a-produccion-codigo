package com.example.dentalturnos.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.dentalturnos.service.FreeSlotCalculator.Busy;
import com.example.dentalturnos.service.FreeSlotCalculator.FreeSlot;
import com.example.dentalturnos.service.FreeSlotCalculator.Window;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Which appointment times are still free on a day: the dentist's weekly windows, cut into steps, minus what is taken or past.
 * The clinic is in Buenos Aires (UTC-3).
 */
class FreeSlotCalculatorTest {

    private static final ZoneId CLINIC = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate DAY = LocalDate.of(2027, 4, 5);
    private static final Instant LONG_BEFORE = Instant.parse("2027-01-01T00:00:00Z");

    private static Window window(String start, String end, int step) {
        return new Window(LocalTime.parse(start), LocalTime.parse(end), step, 1L, "Consultorio 1");
    }

    /** Clinic wall time on DAY as a UTC instant. */
    private static Instant at(String time) {
        return DAY.atTime(LocalTime.parse(time)).atZone(CLINIC).toInstant();
    }

    private static List<String> starts(List<FreeSlot> slots) {
        return slots.stream().map(s -> s.startAt().atZone(CLINIC).toLocalTime().toString()).toList();
    }

    @Test
    void cutsAWindowIntoSteps() {
        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "11:00", 30)), List.of(), LONG_BEFORE);

        assertThat(starts(slots)).containsExactly("09:00", "09:30", "10:00", "10:30");
        assertThat(slots.getFirst().endAt()).isEqualTo(at("09:30"));
    }

    @Test
    void aStepThatDoesNotFitBeforeTheWindowEndsIsNotOffered() {
        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "10:20", 30)), List.of(), LONG_BEFORE);

        assertThat(starts(slots)).containsExactly("09:00", "09:30");
    }

    @Test
    void anAppointmentRemovesOnlyItsOwnStep() {
        var busy = List.of(new Busy(at("09:30"), at("10:00")));

        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "11:00", 30)), busy, LONG_BEFORE);

        assertThat(starts(slots)).containsExactly("09:00", "10:00", "10:30");
    }

    @Test
    void anAppointmentThatOverlapsTwoStepsRemovesBoth() {
        var busy = List.of(new Busy(at("09:45"), at("10:15")));

        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "11:00", 30)), busy, LONG_BEFORE);

        assertThat(starts(slots)).containsExactly("09:00", "10:30");
    }

    @Test
    void anAppointmentThatEndsExactlyWhenAStepStartsDoesNotBlockIt() {
        var busy = List.of(new Busy(at("09:00"), at("09:30")));

        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "10:00", 30)), busy, LONG_BEFORE);

        assertThat(starts(slots)).containsExactly("09:30");
    }

    @Test
    void aStepThatHasAlreadyStartedIsNotOffered() {
        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "10:30", 30)), List.of(), at("09:10"));

        assertThat(starts(slots)).containsExactly("09:30", "10:00");
    }

    @Test
    void aStepStartingRightNowIsNotOffered() {
        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "10:00", 30)), List.of(), at("09:30"));

        assertThat(starts(slots)).isEmpty();
    }

    @Test
    void aDayInThePastHasNothing() {
        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "11:00", 30)), List.of(), at("23:00").plusSeconds(86_400));

        assertThat(slots).isEmpty();
    }

    @Test
    void windowsAreReadInClinicTimeNotUtc() {
        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(window("09:00", "09:30", 30)), List.of(), LONG_BEFORE);

        assertThat(slots.getFirst().startAt()).isEqualTo(Instant.parse("2027-04-05T12:00:00Z"));
    }

    @Test
    void severalWindowsComeOutInTimeOrderWithTheirOffice() {
        var afternoon = new Window(LocalTime.of(15, 0), LocalTime.of(16, 0), 60, 2L, "Consultorio 2");

        var slots = FreeSlotCalculator.compute(DAY, CLINIC, List.of(afternoon, window("09:00", "10:00", 60)), List.of(), LONG_BEFORE);

        assertThat(starts(slots)).containsExactly("09:00", "15:00");
        assertThat(slots.get(1).officeId()).isEqualTo(2L);
        assertThat(slots.get(1).officeName()).isEqualTo("Consultorio 2");
    }
}
