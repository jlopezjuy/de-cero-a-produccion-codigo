package com.example.dentalturnos.service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Which appointment times are still free on a day: the dentist's weekly windows, cut into steps,
 * minus the steps that overlap an active appointment or have already started. Pure: time comes in as arguments.
 */
public final class FreeSlotCalculator {

    /** A weekly availability window, in clinic wall-clock time. */
    public record Window(LocalTime start, LocalTime end, int stepMinutes, Long officeId, String officeName) {}

    /** A period taken by an active appointment: of the dentist (no office) or of somebody else in one office. */
    public record Busy(Instant startAt, Instant endAt, Long officeId) {
        public Busy(Instant startAt, Instant endAt) {
            this(startAt, endAt, null);
        }
    }

    public record FreeSlot(Instant startAt, Instant endAt, Long officeId, String officeName) {}

    private FreeSlotCalculator() {}

    public static List<FreeSlot> compute(LocalDate date, ZoneId zone, List<Window> windows, List<Busy> busy, Instant now) {
        List<FreeSlot> free = new ArrayList<>();
        for (Window window : windows) {
            Duration step = Duration.ofMinutes(window.stepMinutes());
            Instant windowEnd = date.atTime(window.end()).atZone(zone).toInstant();
            for (
                Instant start = date.atTime(window.start()).atZone(zone).toInstant();
                !start.plus(step).isAfter(windowEnd);
                start = start.plus(step)
            ) {
                Instant end = start.plus(step);
                if (isFree(start, end, window.officeId(), busy, now)) {
                    free.add(new FreeSlot(start, end, window.officeId(), window.officeName()));
                }
            }
        }
        free.sort(Comparator.comparing(FreeSlot::startAt));
        return free;
    }

    private static boolean isFree(Instant start, Instant end, Long officeId, List<Busy> busy, Instant now) {
        return (
            start.isAfter(now) &&
            busy
                .stream()
                .noneMatch(
                    b -> (b.officeId() == null || b.officeId().equals(officeId)) && b.startAt().isBefore(end) && b.endAt().isAfter(start)
                )
        );
    }
}
