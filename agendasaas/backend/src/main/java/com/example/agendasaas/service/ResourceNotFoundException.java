package com.example.agendasaas.service;

/** What the caller asked for does not exist, or exists but is not theirs: both look the same from outside (404). */
public class ResourceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
