package com.example.expensetracker.config;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One place to turn exceptions into clean JSON error responses. Because these
 * handlers RETURN a response (instead of letting the servlet do an internal
 * "error dispatch"), Spring Security doesn't get a second chance to rewrite the
 * status — so our intended 401/409/400 actually reaches the client.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Our deliberate HTTP errors: e.g. 401 invalid login, 409 duplicate email. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(ResponseStatusException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", ex.getStatusCode().value());
        body.put("error", ex.getReason() == null ? "Error" : ex.getReason());
        return ResponseEntity.status(ex.getStatusCode()).body(body);
    }

    /** Validation failures (@Valid) -> 400 with a field -> message map. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fields.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", 400);
        body.put("error", "Validation failed");
        body.put("fields", fields);
        return ResponseEntity.badRequest().body(body);
    }
}
