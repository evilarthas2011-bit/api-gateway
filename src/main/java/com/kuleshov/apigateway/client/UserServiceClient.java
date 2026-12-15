package com.kuleshov.apigateway.client;

import com.kuleshov.apigateway.dto.RegisterRequest;
import com.kuleshov.apigateway.dto.UserProfileResponse;
import com.kuleshov.apigateway.exception.DownstreamException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

@Component
public class UserServiceClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final WebClient webClient;
    private final String baseUrl;

    public UserServiceClient(WebClient webClient,
                             @Value("${services.user-service.url}") String baseUrl) {
        this.webClient = webClient;
        this.baseUrl = baseUrl;
    }

    public Mono<Long> createProfile(RegisterRequest request, String token) {
        return webClient.post()
                .uri(baseUrl + "/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "email", request.email(),
                        "password", request.password(),
                        "firstName", request.firstName(),
                        "lastName", request.lastName()))
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::toError)
                .bodyToMono(UserProfileResponse.class)
                .map(UserProfileResponse::id)
                .timeout(TIMEOUT);
    }

    public Mono<Void> deleteProfile(Long profileId, String token) {
        return webClient.delete()
                .uri(baseUrl + "/api/v1/users/{id}", profileId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::toError)
                .toBodilessEntity()
                .timeout(TIMEOUT)
                .then();
    }

    private Mono<? extends Throwable> toError(ClientResponse response) {
        return response.bodyToMono(String.class)
                .defaultIfEmpty("")
                .map(body -> new DownstreamException("user-service", response.statusCode(), body));
    }
}