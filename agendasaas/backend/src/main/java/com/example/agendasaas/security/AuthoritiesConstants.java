package com.example.agendasaas.security;

/**
 * Constants for Spring Security authorities.
 */
public final class AuthoritiesConstants {

    public static final String ADMIN = "ROLE_ADMIN";

    public static final String USER = "ROLE_USER";

    /** Roles inside a company, taken from the user's single active membership and put in the token at login. */
    public static final String OWNER = "ROLE_OWNER";

    public static final String MANAGER = "ROLE_MANAGER";

    public static final String STAFF = "ROLE_STAFF";

    /** A person who books in a company from the mobile app. Not part of the company's staff. */
    public static final String CUSTOMER = "ROLE_CUSTOMER";

    public static final String ANONYMOUS = "ROLE_ANONYMOUS";

    private AuthoritiesConstants() {}
}
