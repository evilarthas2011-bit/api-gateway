# API Gateway

Edge service of the JAC platform: single entry point (port 8080),
JWT verification and routing to Auth / User / Order services.

## Stack
Java 21, Spring Boot 3.4.1, Spring Cloud Gateway (WebFlux) 2024.0.0, JJWT 0.12.6.

## Routes (skeleton)
| Path | Target |
|---|---|
| /api/auth/** | auth-service:8082 |
| /api/v1/users/**, /api/v1/cards/** | user-service:8081 |
| /api/v1/orders/** | order-service:8083 |

## Run
mvn spring-boot:run   (profile local)
Health: http://localhost:8080/actuator/health
Routes: http://localhost:8080/actuator/gateway/routes