package com.example.demo.shared;

import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.core.codec.DecodingException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, ServerWebExchange exchange) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), List.of(), exchange);
    }

    @ExceptionHandler({WebExchangeBindException.class, ConstraintViolationException.class, DecodingException.class})
    public ResponseEntity<ApiError> handleBadRequest(Exception ex, ServerWebExchange exchange) {
        List<String> details;
        if (ex instanceof WebExchangeBindException bindException) {
            details = bindException.getFieldErrors().stream()
                    .map(this::formatFieldError)
                    .collect(Collectors.toList());
        } else if (ex instanceof ConstraintViolationException violationException) {
            details = violationException.getConstraintViolations().stream()
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .toList();
        } else {
            details = List.of("Malformed request payload");
        }
        return buildResponse(HttpStatus.BAD_REQUEST, "Request validation failed", details, exchange);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, ServerWebExchange exchange) {
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", List.of(), exchange);
    }

    private ResponseEntity<ApiError> buildResponse(
            HttpStatus status,
            String message,
            List<String> details,
            ServerWebExchange exchange
    ) {
        ApiError body = new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                exchange.getRequest().getPath().value(),
                details.isEmpty() ? null : details
        );
        return ResponseEntity.status(status).body(body);
    }

    private String formatFieldError(FieldError error) {
        return error.getField() + ": " + error.getDefaultMessage();
    }
}
