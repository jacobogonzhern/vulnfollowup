package com.vulnfollowup.exception;

/** La versión que envía el cliente no es la de la base de datos: otro usuario modificó el registro. Es un 409. */
public class VersionConflictException extends RuntimeException {

    public static final String MESSAGE =
            "Otro usuario ha modificado la vulnerabilidad. Recarga los datos y vuelve a intentarlo.";

    public VersionConflictException() {
        super(MESSAGE);
    }
}
