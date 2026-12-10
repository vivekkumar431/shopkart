package com.shopkart.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidation(
        MethodArgumentNotValidException exception
    ) {

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult()
            .getFieldErrors()
            .forEach(error ->
                errors.put(
                    error.getField(),
                    error.getDefaultMessage()
                )
            );

        return ResponseEntity.badRequest().body(
            Map.of(
                "message", "Validation failed",
                "errors", errors
            )
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<?> handleAuthentication(
        AuthenticationException exception
    ) {

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(Map.of(
                "message", "Invalid email or password"
            ));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> handleStatus(
        ResponseStatusException exception
    ) {

        return ResponseEntity.status(exception.getStatusCode())
            .body(Map.of(
                "message",
                exception.getReason() == null
                    ? "Request failed"
                    : exception.getReason()
            ));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> handleConflict(
        DataIntegrityViolationException exception
    ) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(Map.of(
                "message", "Unable to save duplicate or invalid data"
            ));
    }
}