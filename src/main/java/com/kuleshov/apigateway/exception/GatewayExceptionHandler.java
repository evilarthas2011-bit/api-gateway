package com.kuleshov.apigateway.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GatewayExceptionHandler {

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(WebExchangeBindException ex,
                                                                ServerWebExchange exchange) {
        String message = ex.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, message, exchange);
    }

    @ExceptionHandler(DownstreamException.class)
    public ResponseEntity<Map<String, Object>> handleDownstream(DownstreamException ex,
                                                                ServerWebExchange exchange) {
        HttpStatus status = ex.getStatus().is4xxClientError()
                ? HttpStatus.valueOf(ex.getStatus().value())
                : HttpStatus.BAD_GATEWAY;
        return build(status, ex.getMessage(), exchange);
    }

    @ExceptionHandler(RegistrationFailedException.class)
    public ResponseEntity<Map<String, Object>> handleRegistration(RegistrationFailedException ex,
                                                                  ServerWebExchange exchange) {
        return build(HttpStatus.BAD_GATEWAY, ex.getMessage(), exchange);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex, ServerWebExchange exchange) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal gateway error", exchange);
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String message,
                                                      ServerWebExchange exchange) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("path", exchange.getRequest().getURI().getPath());
        return ResponseEntity.status(status).body(body);
    }
}