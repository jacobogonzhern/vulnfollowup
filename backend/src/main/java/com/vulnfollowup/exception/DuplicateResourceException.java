package com.vulnfollowup.exception;

/** Ya existe un recurso con ese valor único (por ejemplo, el nombre de un activo). Es un 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
