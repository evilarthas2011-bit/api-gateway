package com.kuleshov.apigateway.service;

import com.kuleshov.apigateway.client.AuthServiceClient;
import com.kuleshov.apigateway.client.UserServiceClient;
import com.kuleshov.apigateway.dto.RegisterRequest;
import com.kuleshov.apigateway.dto.RegistrationResponse;
import com.kuleshov.apigateway.exception.RegistrationFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final AuthServiceClient authClient;
    private final UserServiceClient userClient;

    public RegistrationService(AuthServiceClient authClient, UserServiceClient userClient) {
        this.authClient = authClient;
        this.userClient = userClient;
    }

    public Mono<RegistrationResponse> register(RegisterRequest request) {
        return authClient.adminToken()
                .flatMap(token -> userClient.createProfile(request, token)
                        .flatMap(profileId -> authClient.register(request, profileId)
                                .map(credentials -> {
                                    log.info("Registered user: profileId={}, login={}",
                                            profileId, credentials.login());
                                    return new RegistrationResponse(
                                            profileId,
                                            request.email(),
                                            credentials.login(),
                                            credentials.role());
                                })
                                .onErrorResume(error -> rollback(profileId, token, error))
                        )
                );
    }

    private Mono<RegistrationResponse> rollback(Long profileId, String token, Throwable cause) {
        log.warn("Auth registration failed, rolling back profile {}: {}", profileId, cause.getMessage());

        return userClient.deleteProfile(profileId, token)
                .thenReturn(Boolean.TRUE)
                .onErrorReturn(Boolean.FALSE)
                .flatMap(deleted -> Mono.error(new RegistrationFailedException(
                        deleted
                                ? "Registration failed in Auth Service; user profile was rolled back"
                                : "Registration failed and rollback failed; profile " + profileId
                                + " requires manual cleanup",
                        cause)));
    }
}