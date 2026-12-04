package com.example.agendasaas.service;

/**
 * The employee already has an active booking in the requested time range.
 */
public class BookingOverlapException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BookingOverlapException() {
        super("The employee already has an active booking in that time range.");
    }
}
