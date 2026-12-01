package com.smartseat.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
        ResourceNotFoundException ex,
        HttpServletRequest request
    ) {
        return build(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage(), request, null, null, null);
    }

    @ExceptionHandler({DuplicateResourceException.class, ConflictException.class})
    public ResponseEntity<ErrorResponse> handleConflict(
        RuntimeException ex,
        HttpServletRequest request
    ) {
        return build(HttpStatus.CONFLICT, "Conflict", ex.getMessage(), request, null, null, null);
    }

    @ExceptionHandler(InsufficientCapacityException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientCapacity(
        InsufficientCapacityException ex,
        HttpServletRequest request
    ) {
        return build(
            HttpStatus.BAD_REQUEST,
            "Insufficient Capacity",
            ex.getMessage(),
            request,
            null,
            ex.getRequiredSeats(),
            ex.getAvailableSeats()
        );
    }

    @ExceptionHandler({InvalidAllocationException.class, IllegalArgumentException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(
        RuntimeException ex,
        HttpServletRequest request
    ) {
        return build(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage(), request, null, null, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
        MethodArgumentNotValidException ex,
        HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(err.getField(), err.getDefaultMessage());
        }
        String summary = fieldErrors.isEmpty()
            ? "Validation failed"
            : "Validation failed: " + String.join("; ", fieldErrors.values());
        return build(HttpStatus.BAD_REQUEST, "Validation Error", summary, request, fieldErrors, null, null);
    }

    @ExceptionHandler({BadCredentialsException.class, AuthenticationException.class})
    public ResponseEntity<ErrorResponse> handleAuthentication(
        Exception ex,
        HttpServletRequest request
    ) {
        return build(HttpStatus.UNAUTHORIZED, "Unauthorized", ex.getMessage(), request, null, null, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
        AccessDeniedException ex,
        HttpServletRequest request
    ) {
        return build(
            HttpStatus.FORBIDDEN,
            "Forbidden",
            "You do not have permission to perform this action.",
            request,
            null,
            null,
            null
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(
        DataIntegrityViolationException ex,
        HttpServletRequest request
    ) {
        return build(
            HttpStatus.CONFLICT,
            "Data Integrity Violation",
            "Duplicate or invalid database record: constraint violation.",
            request,
            null,
            null,
            null
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(
        Exception ex,
        HttpServletRequest request
    ) {
        return build(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Internal Server Error",
            ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred.",
            request,
            null,
            null,
            null
        );
    }

    private ResponseEntity<ErrorResponse> build(
        HttpStatus status,
        String error,
        String message,
        HttpServletRequest request,
        Map<String, String> fieldErrors,
        Integer requiredSeats,
        Integer availableSeats
    ) {
        ErrorResponse body = ErrorResponse.builder()
            .timestamp(Instant.now())
            .status(status.value())
            .error(error)
            .message(message)
            .detail(message)
            .path(request.getRequestURI())
            .fieldErrors(fieldErrors)
            .requiredSeats(requiredSeats)
            .availableSeats(availableSeats)
            .build();
        return ResponseEntity.status(status).body(body);
    }
}
