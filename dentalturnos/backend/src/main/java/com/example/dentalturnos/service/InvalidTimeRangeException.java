package com.example.dentalturnos.service;

/**
 * The time range is empty or ends before it starts.
 */
public class InvalidTimeRangeException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidTimeRangeException(String message) {
        super(message);
    }
}
