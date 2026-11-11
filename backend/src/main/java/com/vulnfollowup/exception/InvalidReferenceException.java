package com.vulnfollowup.exception;

/** Un campo apunta a algo que no existe (por ejemplo, un providerId inexistente). Es un 400. */
public class InvalidReferenceException extends RuntimeException {

    private final String field;

    public InvalidReferenceException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
