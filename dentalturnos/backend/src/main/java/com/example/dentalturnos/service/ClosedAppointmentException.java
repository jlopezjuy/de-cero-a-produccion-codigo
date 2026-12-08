package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.enumeration.AppointmentStatus;

/**
 * A completed or missed appointment is history: it can no longer be changed or deleted.
 */
public class ClosedAppointmentException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ClosedAppointmentException(AppointmentStatus status) {
        super("An appointment in status " + status + " cannot be changed or deleted.");
    }
}
