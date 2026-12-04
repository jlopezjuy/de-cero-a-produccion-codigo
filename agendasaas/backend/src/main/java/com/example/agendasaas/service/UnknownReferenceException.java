package com.example.agendasaas.service;

/**
 * A row points at another row that does not exist for the current company (it may exist for another one).
 */
public class UnknownReferenceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String entityName;
    private final String field;

    public UnknownReferenceException(String entityName, String field) {
        super("The " + field + " does not exist");
        this.entityName = entityName;
        this.field = field;
    }

    public String getEntityName() {
        return entityName;
    }

    public String getField() {
        return field;
    }
}
