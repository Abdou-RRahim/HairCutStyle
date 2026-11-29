package com.haircutstyle.reservation.exception;

import com.haircutstyle.reservation.client.AvailabilityIntegrationException;
import com.haircutstyle.reservation.client.CatalogIntegrationException;
import com.haircutstyle.reservation.client.PaymentIntegrationException;

import io.grpc.Status;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ReservationNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(
            ReservationNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<Map<String, Object>> handleIdempotencyConflict(
            IdempotencyConflictException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(
            IllegalArgumentException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fieldError ->
                        fieldError.getField() + ": "
                                + fieldError.getDefaultMessage()
                )
                .collect(Collectors.joining("; "));

        return error(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<Map<String, Object>> handleMissingHeader(
            MissingRequestHeaderException exception) {
        return error(
                HttpStatus.BAD_REQUEST,
                "L'en-tête obligatoire est manquant : "
                        + exception.getHeaderName()
        );
    }

    @ExceptionHandler(AvailabilityIntegrationException.class)
    public ResponseEntity<Map<String, Object>> handleAvailabilityFailure(
            AvailabilityIntegrationException exception) {
        HttpStatus status = switch (exception.getGrpcCode()) {
            case ALREADY_EXISTS, FAILED_PRECONDITION ->
                    HttpStatus.CONFLICT;
            case INVALID_ARGUMENT ->
                    HttpStatus.BAD_REQUEST;
            case UNAVAILABLE, DEADLINE_EXCEEDED ->
                    HttpStatus.SERVICE_UNAVAILABLE;
            default ->
                    HttpStatus.BAD_GATEWAY;
        };

        return error(status, exception.getMessage());
    }

    @ExceptionHandler({
            CatalogIntegrationException.class,
            PaymentIntegrationException.class
    })
    public ResponseEntity<Map<String, Object>> handleExternalServiceFailure(
            RuntimeException exception) {
        return error(HttpStatus.BAD_GATEWAY, exception.getMessage());
    }

    private ResponseEntity<Map<String, Object>> error(
            HttpStatus status,
            String message) {
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(),
                "error", message
        ));
    }
}