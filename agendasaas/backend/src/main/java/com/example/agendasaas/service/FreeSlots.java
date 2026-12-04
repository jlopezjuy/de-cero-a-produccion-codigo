package com.example.agendasaas.service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * The starts a customer can pick on one day: inside the working windows, every {@value #STEP_MINUTES} minutes,
 * with room for the whole service, not touching a busy interval and not in the past. Pure: no clock, no database.
 */
public final class FreeSlots {

    public static final int STEP_MINUTES = 15;

    /** A working window of the employee, as wall-clock times in the company's zone. */
    public record Window(LocalTime start, LocalTime end) {}

    /** A booking that is still active. */
    public record Busy(Instant start, Instant end) {}

    private FreeSlots() {}

    public static List<Instant> compute(LocalDate day, ZoneId zone, List<Window> windows, List<Busy> busy, int durationMinutes, Instant now) {
        Duration duration = Duration.ofMinutes(durationMinutes);
        List<Instant> slots = new ArrayList<>();
        for (Window window : windows.stream().sorted(java.util.Comparator.comparing(Window::start)).toList()) {
            Instant windowEnd = day.atTime(window.end()).atZone(zone).toInstant();
            Instant start = day.atTime(window.start()).atZone(zone).toInstant();
            while (!start.plus(duration).isAfter(windowEnd)) {
                if (isFree(start, start.plus(duration), busy, now)) {
                    slots.add(start);
                }
                start = start.plus(Duration.ofMinutes(STEP_MINUTES));
            }
        }
        return slots;
    }

    private static boolean isFree(Instant start, Instant end, List<Busy> busy, Instant now) {
        return start.isAfter(now) && busy.stream().noneMatch(b -> b.start().isBefore(end) && b.end().isAfter(start));
    }
}
