package com.example.dentalturnos.service;

/**
 * The record cannot be deleted while others point to it.
 */
public class RecordInUseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RecordInUseException(String message) {
        super(message);
    }
}
