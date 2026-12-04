package com.example.agendasaas.security;

/** Thrown when a request tries to write data for a company other than the one in its token. */
public class TenantMismatchException extends RuntimeException {

    public TenantMismatchException() {
        super("The resource belongs to another company.");
    }
}
