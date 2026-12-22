package com.kuleshov.apigateway.controller;

import com.kuleshov.apigateway.dto.RegisterRequest;
import com.kuleshov.apigateway.dto.RegistrationResponse;
import com.kuleshov.apigateway.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/auth")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register")
    public Mono<ResponseEntity<RegistrationResponse>> register(
            @Valid @RequestBody Mono<RegisterRequest> request) {
        return request.flatMap(registrationService::register)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }
}