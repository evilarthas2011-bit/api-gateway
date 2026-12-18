package com.kuleshov.apigateway.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserProfileResponse(
        Long id,
        String email,
        String firstName,
        String lastName
)
{ }