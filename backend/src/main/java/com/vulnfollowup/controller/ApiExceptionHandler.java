package com.vulnfollowup.controller;

import com.vulnfollowup.dto.ErrorDetail;
import com.vulnfollowup.dto.ErrorResponse;
import com.vulnfollowup.exception.DuplicateResourceException;
import com.vulnfollowup.exception.InvalidReferenceException;
import com.vulnfollowup.exception.InvalidStateTransitionException;
import com.vulnfollowup.exception.ResourceNotFoundException;
import com.vulnfollowup.exception.ValidationFailedException;
import com.vulnfollowup.exception.VersionConflictException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.ArrayList;
import java.util.List;

/**
 * Convierte las excepciones de los controladores en respuestas con el formato ErrorResponse.
 * Los errores que ocurren antes de llegar al controlador (falta de token) los gestiona
 * RestSecurityHandlers.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /** Login con usuario o contraseña incorrectos, o con un usuario desactivado: 401. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(HttpServletRequest request) {
        // El mismo mensaje en todos los casos, para no revelar si el usuario existe o está desactivado
        return build(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos", request);
    }

    /** @PreAuthorize rechaza la acción porque el rol no es el adecuado: 403. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "Tu rol no permite esta acción", request);
    }

    /** Datos que no pasan las validaciones (@NotBlank, @Size...): 400 con el detalle por campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex,
                                                          HttpServletRequest request) {
        List<ErrorDetail> details = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            details.add(new ErrorDetail(error.getField(), error.getDefaultMessage()));
        }
        ErrorResponse body = ErrorResponse.of(HttpStatus.BAD_REQUEST, "Datos no válidos",
                request.getRequestURI(), details);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /** Cuerpo vacío o que no es un JSON válido: 400. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido", request);
    }

    /** Falta el fichero del multipart (parte «file»): 400 con el campo en details. */
    @ExceptionHandler(org.springframework.web.multipart.support.MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingPart(
            org.springframework.web.multipart.support.MissingServletRequestPartException ex,
            HttpServletRequest request) {
        ErrorResponse body = ErrorResponse.of(HttpStatus.BAD_REQUEST, "Datos no válidos", request.getRequestURI(),
                List.of(new ErrorDetail(ex.getRequestPartName(), "Falta el fichero")));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /** Fichero más grande de lo permitido (spring.servlet.multipart.max-file-size): 400. */
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleTooBig(HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "El fichero es demasiado grande (máximo 5 MB)", request);
    }

    /** El recurso pedido no existe: 404. */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    /**
     * Valor único repetido (nombre de activo): 409. DataIntegrityViolationException cubre el caso de dos
     * altas simultáneas con el mismo nombre, que solo detecta el UNIQUE de la base de datos.
     */
    @ExceptionHandler({DuplicateResourceException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ErrorResponse> handleConflict(Exception ex, HttpServletRequest request) {
        String message = ex instanceof DuplicateResourceException
                ? ex.getMessage()
                : "La operación entra en conflicto con datos existentes";
        return build(HttpStatus.CONFLICT, message, request);
    }

    /**
     * La versión del cliente no es la de la base de datos: 409. ObjectOptimisticLockingFailureException cubre
     * el caso de dos peticiones simultáneas que pasan la comprobación a la vez y chocan en el UPDATE (@Version).
     */
    @ExceptionHandler({VersionConflictException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ErrorResponse> handleVersionConflict(HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, VersionConflictException.MESSAGE, request);
    }

    /** Datos que rompen una regla de negocio (CVSS incoherente, activo inactivo...): 400 con details. */
    @ExceptionHandler(ValidationFailedException.class)
    public ResponseEntity<ErrorResponse> handleValidationFailed(ValidationFailedException ex,
                                                                HttpServletRequest request) {
        ErrorResponse body = ErrorResponse.of(HttpStatus.BAD_REQUEST, ex.getMessage(),
                request.getRequestURI(), ex.getDetails());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /** Un parámetro de la URL con un valor imposible (por ejemplo ?severity=PATATA): 400 con el campo en details. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                            HttpServletRequest request) {
        ErrorResponse body = ErrorResponse.of(HttpStatus.BAD_REQUEST, "Parámetro no válido",
                request.getRequestURI(),
                List.of(new ErrorDetail(ex.getName(), "Valor no válido: " + ex.getValue())));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /** Cambio de estado que el ciclo de remediación no permite: 400. */
    @ExceptionHandler(InvalidStateTransitionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTransition(InvalidStateTransitionException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    /** Un campo apunta a algo que no existe (providerId): 400 con el campo en details. */
    @ExceptionHandler(InvalidReferenceException.class)
    public ResponseEntity<ErrorResponse> handleInvalidReference(InvalidReferenceException ex,
                                                                HttpServletRequest request) {
        ErrorResponse body = ErrorResponse.of(HttpStatus.BAD_REQUEST, "Datos no válidos",
                request.getRequestURI(), List.of(new ErrorDetail(ex.getField(), ex.getMessage())));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status, message, request.getRequestURI()));
    }
}
