package com.example.agendasaas.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.agendasaas.service.FreeSlots.Busy;
import com.example.agendasaas.service.FreeSlots.Window;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The free starts of a day: working windows minus busy intervals, in the company's own time zone. */
class FreeSlotsTest {

    private static final ZoneId BUENOS_AIRES = ZoneId.of("America/Argentina/Buenos_Aires"); // UTC-3, no DST
    private static final LocalDate MONDAY = LocalDate.of(2030, 1, 7);
    private static final Instant LONG_BEFORE = Instant.parse("2029-01-01T00:00:00Z");

    private static Window window(String from, String to) {
        return new Window(LocalTime.parse(from), LocalTime.parse(to));
    }

    private static Instant local(String time) {
        return MONDAY.atTime(LocalTime.parse(time)).atZone(BUENOS_AIRES).toInstant();
    }

    @Test
    void startsEveryFifteenMinutesAndTheLastOneStillFitsTheService() {
        List<Instant> slots = FreeSlots.compute(MONDAY, BUENOS_AIRES, List.of(window("09:00", "10:00")), List.of(), 30, LONG_BEFORE);

        assertThat(slots).containsExactly(local("09:00"), local("09:15"), local("09:30"));
    }

    @Test
    void aBusyIntervalRemovesEveryStartThatWouldOverlapIt() {
        Busy busy = new Busy(local("10:00"), local("10:30"));

        List<Instant> slots = FreeSlots.compute(MONDAY, BUENOS_AIRES, List.of(window("09:00", "11:00")), List.of(busy), 30, LONG_BEFORE);

        assertThat(slots).containsExactly(local("09:00"), local("09:15"), local("09:30"), local("10:30"));
    }

    @Test
    void aSlotThatStartsWhereABookingEndsIsFree() {
        Busy busy = new Busy(local("09:00"), local("09:30"));

        List<Instant> slots = FreeSlots.compute(MONDAY, BUENOS_AIRES, List.of(window("09:00", "10:00")), List.of(busy), 30, LONG_BEFORE);

        assertThat(slots).containsExactly(local("09:30"));
    }

    @Test
    void aSplitShiftOffersBothWindowsAndNothingBetween() {
        List<Instant> slots = FreeSlots.compute(
            MONDAY,
            BUENOS_AIRES,
            List.of(window("09:00", "10:00"), window("14:00", "15:00")),
            List.of(),
            60,
            LONG_BEFORE
        );

        assertThat(slots).containsExactly(local("09:00"), local("14:00"));
    }

    @Test
    void startsInThePastAreNotOffered() {
        Instant now = local("09:20");

        List<Instant> slots = FreeSlots.compute(MONDAY, BUENOS_AIRES, List.of(window("09:00", "10:00")), List.of(), 30, now);

        assertThat(slots).containsExactly(local("09:30"));
    }

    @Test
    void aServiceLongerThanTheWindowHasNoSlots() {
        assertThat(FreeSlots.compute(MONDAY, BUENOS_AIRES, List.of(window("09:00", "09:30")), List.of(), 45, LONG_BEFORE)).isEmpty();
    }

    @Test
    void noWorkingHoursMeansNoSlots() {
        assertThat(FreeSlots.compute(MONDAY, BUENOS_AIRES, List.of(), List.of(), 30, LONG_BEFORE)).isEmpty();
    }
}
