package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Business rule RF6: which appointment status changes are valid.
 */
public final class AppointmentStatusTransitions {

    private static final Map<AppointmentStatus, Set<AppointmentStatus>> ALLOWED = new EnumMap<>(
        Map.of(
            AppointmentStatus.BOOKED,
            EnumSet.of(AppointmentStatus.CONFIRMED, AppointmentStatus.CANCELLED),
            AppointmentStatus.CONFIRMED,
            EnumSet.of(AppointmentStatus.COMPLETED, AppointmentStatus.NO_SHOW, AppointmentStatus.CANCELLED),
            AppointmentStatus.CANCELLED,
            EnumSet.noneOf(AppointmentStatus.class),
            AppointmentStatus.COMPLETED,
            EnumSet.noneOf(AppointmentStatus.class),
            AppointmentStatus.NO_SHOW,
            EnumSet.noneOf(AppointmentStatus.class)
        )
    );

    private AppointmentStatusTransitions() {}

    /** A status that stays the same is not a transition and is always allowed. */
    public static boolean isAllowed(AppointmentStatus from, AppointmentStatus to) {
        return from == to || ALLOWED.get(from).contains(to);
    }

    public static void requireAllowed(AppointmentStatus from, AppointmentStatus to) {
        if (!isAllowed(from, to)) {
            throw new InvalidStatusTransitionException(from, to);
        }
    }
}
