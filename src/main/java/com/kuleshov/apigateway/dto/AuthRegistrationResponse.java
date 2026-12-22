package com.kuleshov.apigateway.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AuthRegistrationResponse(
        Long id,
        String login,
        String role
) {
}