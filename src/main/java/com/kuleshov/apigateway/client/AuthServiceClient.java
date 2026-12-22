package com.kuleshov.apigateway.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.kuleshov.apigateway.config.GatewayProperties;
import com.kuleshov.apigateway.dto.AuthRegistrationResponse;
import com.kuleshov.apigateway.dto.RegisterRequest;
import com.kuleshov.apigateway.exception.DownstreamException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class AuthServiceClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final WebClient webClient;
    private final String baseUrl;
    private final GatewayProperties properties;

    public AuthServiceClient(WebClient webClient,
                             @Value("${services.auth-service.url}") String baseUrl,
                             GatewayProperties properties) {
        this.webClient = webClient;
        this.baseUrl = baseUrl;
        this.properties = properties;
    }

    public Mono<String> adminToken() {
        return webClient.post()
                .uri(baseUrl + "/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "login", properties.admin().login(),
                        "password", properties.admin().password()))
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::toError)
                .bodyToMono(JsonNode.class)
                .map(json -> json.path("accessToken").asText())
                .timeout(TIMEOUT);
    }

    public Mono<AuthRegistrationResponse> register(RegisterRequest request, Long userId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("login", request.email());
        body.put("password", request.password());
        body.put("userId", userId);

        return webClient.post()
                .uri(baseUrl + "/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::toError)
                .bodyToMono(AuthRegistrationResponse.class)
                .timeout(TIMEOUT);
    }

    private Mono<? extends Throwable> toError(ClientResponse response) {
        return response.bodyToMono(String.class)
                .defaultIfEmpty("")
                .map(body -> new DownstreamException("auth-service", response.statusCode(), body));
    }
}