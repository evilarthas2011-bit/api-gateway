package com.kuleshov.apigateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "GATEWAY_ADMIN_LOGIN=admin",
                "GATEWAY_ADMIN_PASSWORD=adminPassword",
                "services.auth-service.url=http://localhost:8082",
                "services.user-service.url=http://localhost:8081",
                "services.order-service.url=http://localhost:8083",
                "services.payment-service.url=http://localhost:8084"
        }
)
@DisplayName("Gateway context: Spring Security does not block routes")
class ApiGatewayApplicationTests {

    @LocalServerPort
    private int port;

    @Test
    @DisplayName("actuator health is reachable without credentials")
    void actuatorHealth_isOpen() {
        WebTestClient client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();

        client.get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().doesNotExist(HttpHeaders.WWW_AUTHENTICATE);
    }

    @Test
    @DisplayName("protected route without token returns 401 JSON from JWT filter, not Basic auth")
    void protectedRoute_withoutToken_returns401FromJwtFilter() {
        WebTestClient client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();

        client.get().uri("/api/v1/orders")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
                .expectHeader().doesNotExist(HttpHeaders.WWW_AUTHENTICATE)
                .expectBody()
                .jsonPath("$.message").isEqualTo("Authentication required");
    }
}
