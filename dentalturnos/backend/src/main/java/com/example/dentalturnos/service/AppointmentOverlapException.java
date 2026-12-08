package com.example.dentalturnos.service;

/**
 * The dentist or the office already has an active appointment in the requested time range.
 */
public class AppointmentOverlapException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private AppointmentOverlapException(String message) {
        super(message);
    }

    public static AppointmentOverlapException forDentist() {
        return new AppointmentOverlapException("The dentist already has an active appointment in that time range.");
    }

    public static AppointmentOverlapException forOffice() {
        return new AppointmentOverlapException("The office already has an active appointment in that time range.");
    }
}
