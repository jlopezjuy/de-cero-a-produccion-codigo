package com.example.dentalturnos.service;

/**
 * The appointment ends before it starts.
 */
public class InvalidTimeRangeException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidTimeRangeException() {
        super("End time must not be before start time");
    }

    public InvalidTimeRangeException(String message) {
        super(message);
    }
}
