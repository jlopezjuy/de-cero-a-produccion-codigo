package com.example.ministock.service;

/**
 * A stock rule was broken: not enough stock, a sale or purchase in the wrong state, a purchase that can no longer be edited.
 * The code becomes the message key of the 409 response ("error." + code).
 */
public class StockConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String code;

    public StockConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
