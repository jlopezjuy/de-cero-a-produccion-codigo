package com.example.dentalturnos.service;

/**
 * The request describes an appointment that cannot exist.
 */
public class InvalidAppointmentException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String errorKey;

    public InvalidAppointmentException(String message, String errorKey) {
        super(message);
        this.errorKey = errorKey;
    }

    public String getErrorKey() {
        return errorKey;
    }
}
