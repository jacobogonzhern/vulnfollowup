package com.vulnfollowup.exception;

public class VersionConflictException extends RuntimeException {

    public static final String MESSAGE =
            "Otro usuario ha modificado la vulnerabilidad. Recarga los datos y vuelve a intentarlo.";

    public VersionConflictException() {
        super(MESSAGE);
    }
}
