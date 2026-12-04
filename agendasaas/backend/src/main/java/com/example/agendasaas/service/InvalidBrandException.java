package com.example.agendasaas.service;

/**
 * The brand a company chose cannot be used: not a colour, unreadable, or a radius out of range.
 */
public class InvalidBrandException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidBrandException(String message) {
        super(message);
    }
}
