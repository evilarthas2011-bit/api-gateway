package com.kuleshov.apigateway.exception;

import org.springframework.http.HttpStatusCode;

public class DownstreamException extends RuntimeException {

    private final String service;
    private final HttpStatusCode status;

    public DownstreamException(String service, HttpStatusCode status, String body) {
        super(service + " returned " + status.value() + ": " + body);
        this.service = service;
        this.status = status;
    }

    public String getService() {
        return service;
    }

    public HttpStatusCode getStatus() {
        return status;
    }
}