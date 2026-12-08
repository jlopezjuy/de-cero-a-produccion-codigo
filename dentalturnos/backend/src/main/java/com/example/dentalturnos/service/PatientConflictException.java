package com.example.dentalturnos.service;

/**
 * The change clashes with stored data. The message never carries personal data.
 */
public class PatientConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PatientConflictException(String message) {
        super(message);
    }
}
