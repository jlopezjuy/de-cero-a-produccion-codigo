package com.example.dentalturnos.service;

/**
 * A patient tried to cancel less than 24 hours before the appointment (RF5).
 */
public class CancellationTooLateException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CancellationTooLateException() {
        super("Appointments can only be cancelled online at least 24 hours before they start. Please call the clinic.");
    }
}
