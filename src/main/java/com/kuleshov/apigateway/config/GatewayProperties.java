package com.kuleshov.apigateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gateway")
public record GatewayProperties(Admin admin) {

    public record Admin(String login, String password) {
    }
}