package com.vulnfollowup.exception;

/** Cambio de estado que el ciclo de remediación no permite. Es un 400. */
public class InvalidStateTransitionException extends RuntimeException {

    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
