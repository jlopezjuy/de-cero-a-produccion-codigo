package com.example.agendasaas.service;

/** The request is valid but the current state of the data does not allow it (409). */
public class ConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        super(message);
    }
}
