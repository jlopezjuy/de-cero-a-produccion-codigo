package com.example.agendasaas.service;

/**
 * A booking cannot end before it starts.
 */
public class InvalidTimeRangeException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidTimeRangeException() {
        super("A booking cannot end before it starts.");
    }
}
