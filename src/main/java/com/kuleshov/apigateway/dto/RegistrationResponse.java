package com.kuleshov.apigateway.dto;

public record RegistrationResponse(
        Long userId,
        String email,
        String login,
        String role
) {
}