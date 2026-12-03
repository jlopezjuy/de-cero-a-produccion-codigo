package com.example.dentalturnos.service;

/**
 * The requested time is not one the dentist offers (outside their windows, not on a step boundary, or already past).
 */
public class SlotNotAvailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SlotNotAvailableException() {
        super("That time is not available for this dentist.");
    }
}
