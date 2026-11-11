package com.vulnfollowup.exception;

/** El recurso pedido no existe. El ApiExceptionHandler lo convierte en un 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
