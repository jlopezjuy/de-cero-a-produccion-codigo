package com.example.dentalturnos.web.rest.errors;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;
import tech.jhipster.web.rest.errors.ProblemDetailWithCause.ProblemDetailWithCauseBuilder;

/**
 * Thrown when a dentist already has an active appointment in the requested time range.
 */
@SuppressWarnings("java:S110") // Inheritance tree of classes should not be too deep
public class AppointmentConflictException extends ErrorResponseException {

    private static final long serialVersionUID = 1L;

    public AppointmentConflictException() {
        super(
            HttpStatus.CONFLICT,
            ProblemDetailWithCauseBuilder.instance()
                .withStatus(HttpStatus.CONFLICT.value())
                .withType(URI.create(ErrorConstants.PROBLEM_BASE_URL + "/appointment-overlap"))
                .withTitle("Appointment overlaps an existing one")
                .withDetail("The dentist already has an active appointment in that time range.")
                .build(),
            null
        );
    }
}
