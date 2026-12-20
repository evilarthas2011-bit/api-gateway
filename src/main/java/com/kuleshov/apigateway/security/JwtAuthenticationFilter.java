package com.kuleshov.apigateway.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private static final List<String> WHITELIST = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/refresh"
    );

    private final JwtTokenValidator tokenValidator;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(JwtTokenValidator tokenValidator, ObjectMapper objectMapper) {
        this.tokenValidator = tokenValidator;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        ServerHttpRequest.Builder builder = request.mutate();
        builder.headers(headers -> {
            headers.remove(USER_ID_HEADER);
            headers.remove(USER_ROLE_HEADER);
        });

        if (isWhitelisted(path)) {
            return chain.filter(exchange.mutate().request(builder.build()).build());
        }

        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return unauthorized(exchange, "Authentication required");
        }

        String token = authorization.substring(7);
        return tokenValidator.parse(token)
                .onErrorMap(ex -> !(ex instanceof InvalidTokenException),
                        InvalidTokenException::new)
                .flatMap(jwt -> authorize(exchange, chain, builder, path, jwt))
                .onErrorResume(InvalidTokenException.class, ex -> {
                    log.warn("JWT rejected for {}: {}", path, ex.getCause() != null
                            ? ex.getCause().getMessage() : ex.getMessage());
                    return unauthorized(exchange, "Invalid or expired token");
                });
    }

    private Mono<Void> authorize(ServerWebExchange exchange,
                                 GatewayFilterChain chain,
                                 ServerHttpRequest.Builder builder,
                                 String path,
                                 Jwt jwt) {
        String type = jwt.getClaimAsString("type");
        if (type != null && !"ACCESS".equals(type)) {
            return unauthorized(exchange, "Refresh token cannot be used for API access");
        }

        String subject = jwt.getSubject();
        String role = jwt.getClaimAsString("role");
        if (subject == null || role == null) {
            log.warn("JWT rejected for {}: missing sub or role claim", path);
            return unauthorized(exchange, "Invalid or expired token");
        }

        builder.header(USER_ID_HEADER, subject);
        builder.header(USER_ROLE_HEADER, role);

        return chain.filter(exchange.mutate().request(builder.build()).build());
    }

    private boolean isWhitelisted(String path) {
        return path.startsWith("/actuator")
                || path.startsWith("/.well-known/")
                || WHITELIST.contains(path);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("error", HttpStatus.UNAUTHORIZED.getReasonPhrase());
        body.put("message", message);
        body.put("path", exchange.getRequest().getURI().getPath());

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException ex) {
            bytes = "{\"status\":401,\"error\":\"Unauthorized\"}".getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }

    private static final class InvalidTokenException extends RuntimeException {
        private InvalidTokenException(Throwable cause) {
            super(cause);
        }
    }
}
