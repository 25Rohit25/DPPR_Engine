package com.dppr.payment.exception;

import com.dppr.common.exception.DuplicatePaymentException;
import com.dppr.common.exception.FraudDetectedException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.dppr.payment.service.IdempotencyKeyValidator;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final IdempotencyKeyValidator idempotencyKeyValidator;
    private final ObjectMapper objectMapper;

    @ExceptionHandler(DuplicatePaymentException.class)
    public ResponseEntity<Object> handleDuplicatePaymentException(DuplicatePaymentException ex) {
        log.warn("Handling DuplicatePaymentException for key: {}", ex.getIdempotencyKey());

        // Try to fetch the cached successful response from Redis or DB
        String cachedResponse = idempotencyKeyValidator.getCachedResponseOrStatus(ex.getIdempotencyKey());

        if (cachedResponse != null && cachedResponse.startsWith("{")) {
            try {
                // If it is a valid JSON response, return it as it is
                JsonNode jsonResponse = objectMapper.readTree(cachedResponse);
                return ResponseEntity.status(HttpStatus.OK).body(jsonResponse); // Return HTTP 200 with the original
                                                                                // valid response
            } catch (Exception parseException) {
                log.error("Could not parse cached response payload: {}", cachedResponse);
            }
        }

        // If no full JSON response was found (e.g. it was just the "PROCESSING" flag)
        // Then return a 409 Conflict.
        Map<String, String> response = new HashMap<>();
        response.put("error", "Conflict");
        response.put("message", ex.getMessage());
        response.put("status", cachedResponse != null ? cachedResponse : "PROCESSING");

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }

    @ExceptionHandler(FraudDetectedException.class)
    public ResponseEntity<Map<String, String>> handleFraudDetectedException(FraudDetectedException ex) {
        log.warn("Handling FraudDetectedException: {}", ex.getMessage());
        Map<String, String> error = new HashMap<>();
        error.put("error", "Fraud Detection Triggered");
        error.put("message", ex.getMessage());
        // Could be 403 Forbidden or 400 Bad Request depending on exact API design
        // conventions
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneralException(Exception ex) {
        log.error("Internal Server Error: ", ex);
        Map<String, String> error = new HashMap<>();
        error.put("error", "Internal Server Error");
        error.put("message", "An unexpected error occurred: " + ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
