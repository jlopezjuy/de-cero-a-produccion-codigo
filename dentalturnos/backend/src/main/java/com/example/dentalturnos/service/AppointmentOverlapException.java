package com.example.dentalturnos.service;

/**
 * The dentist already has an active appointment in the requested time range.
 */
public class AppointmentOverlapException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AppointmentOverlapException() {
        super("The dentist already has an active appointment in that time range.");
    }
}
