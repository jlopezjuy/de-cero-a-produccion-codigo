package com.example.ministock.web.rest.errors;

import com.example.ministock.service.StockConflictException;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;
import tech.jhipster.web.rest.errors.ProblemDetailWithCause.ProblemDetailWithCauseBuilder;

/**
 * The 409 response for a broken stock rule.
 */
@SuppressWarnings("java:S110") // Inheritance tree of classes should not be too deep
public class StockConflictProblem extends ErrorResponseException {

    private static final long serialVersionUID = 1L;

    public StockConflictProblem(StockConflictException cause) {
        super(
            HttpStatus.CONFLICT,
            ProblemDetailWithCauseBuilder.instance()
                .withStatus(HttpStatus.CONFLICT.value())
                .withType(URI.create(ErrorConstants.PROBLEM_BASE_URL + "/stock-conflict"))
                .withTitle(cause.getMessage())
                .withProperty("message", "error." + cause.getCode())
                .build(),
            null
        );
    }
}
