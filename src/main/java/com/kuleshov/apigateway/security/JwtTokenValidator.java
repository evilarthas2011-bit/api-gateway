package com.kuleshov.apigateway.security;

import com.kuleshov.apigateway.config.JwtProperties;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

/**
 * Validates JWT signatures locally using the Auth Service JWKS endpoint
 * ({@code /.well-known/jwks.json}); keys are cached by Nimbus.
 */
@Component
public class JwtTokenValidator {

    private final ReactiveJwtDecoder decoder;

    public JwtTokenValidator(JwtProperties properties) {
        if (!StringUtils.hasText(properties.jwkSetUri())) {
            throw new IllegalStateException("jwt.jwk-set-uri (JWK_SET_URI) must be configured");
        }
        NimbusReactiveJwtDecoder nimbus = NimbusReactiveJwtDecoder
                .withJwkSetUri(properties.jwkSetUri())
                .build();
        if (StringUtils.hasText(properties.issuer())) {
            nimbus.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        }
        this.decoder = nimbus;
    }

    public Mono<Jwt> parse(String token) {
        return decoder.decode(token);
    }
}
