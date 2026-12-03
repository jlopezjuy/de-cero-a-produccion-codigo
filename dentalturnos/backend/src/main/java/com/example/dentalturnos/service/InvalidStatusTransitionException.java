package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.enumeration.AppointmentStatus;

/**
 * The requested appointment status change is not allowed (RF6).
 */
public class InvalidStatusTransitionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidStatusTransitionException(AppointmentStatus from, AppointmentStatus to) {
        super("An appointment cannot change from " + from + " to " + to + ".");
    }
}
