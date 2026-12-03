package com.example.dentalturnos.service;

/**
 * A booking names a dentist or an office that does not exist.
 */
public class UnknownBookingReferenceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UnknownBookingReferenceException(String what, Long id) {
        super("There is no " + what + " with id " + id + ".");
    }
}
