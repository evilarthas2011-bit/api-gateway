# API Gateway

Single entry point of the JAC platform (port **8080**):
JWT verification (RS256 via Auth Service JWKS), identity header injection and
routing to Auth / User / Order / Payment services.

## Stack

Java 21, Spring Boot 3.4.1, Spring Cloud Gateway (WebFlux), Spring Security
OAuth2 JOSE (`NimbusReactiveJwtDecoder`), WebClient.

## Routes

| Path | Target |
| --- | --- |
| `/api/auth/login`, `/api/auth/refresh` | auth-service:8082 |
| `/api/auth/register` | handled by gateway (`RegistrationController` + `RegistrationService`) |
| `/api/v1/users/**`, `/api/v1/cards/**` | user-service:8081 |
| `/api/v1/orders/**`, `/api/v1/items/**` | order-service:8083 |
| `/api/payments/**` | payment-service:8084 |

`/actuator/**` and `/.well-known/**` pass through without a token.

## Security

- `JwtTokenValidator` downloads and caches keys from the Auth Service JWKS
  endpoint (`JWK_SET_URI`, default `http://localhost:8082/.well-known/jwks.json`)
  and validates token signatures locally. If `JWT_ISSUER` is set, `iss` must match.
- `JwtAuthenticationFilter` (global gateway filter):
  - rejects requests without a valid `Bearer` access token with `401`;
  - rejects refresh tokens (`type != ACCESS`);
  - strips client-supplied `X-User-Id` / `X-User-Role` headers and sets them
    from the validated JWT (`sub`, `role`);
  - lets whitelisted paths (`/api/auth/login`, `/api/auth/register`,
    `/api/auth/refresh`, `/actuator/**`, `/.well-known/**`) pass through.
- Spring Security's default HTTP Basic/CSRF protection is disabled in
  `SecurityConfig`; authorization is enforced by the gateway filter and by each
  downstream service (which validates the same JWT again).

## Registration flow

`POST /api/auth/register` (`email`, `password`, `firstName`, `lastName`):

1. Obtain an admin token from auth-service (`GATEWAY_ADMIN_LOGIN`/`GATEWAY_ADMIN_PASSWORD`).
2. Create the user profile in user-service (`POST /api/v1/users` with `email`, `name`, `surname`).
3. Register credentials in auth-service with `login = email` and `userId = profileId`,
   so the JWT `sub` equals the profile id used by user/order/payment services.
4. If step 3 fails, the created profile is deleted (compensating rollback);
   if rollback also fails a `502` with a manual cleanup message is returned.

## Configuration

| Variable | Default | Description |
| --- | --- | --- |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / required | PostgreSQL credentials shared by the databases in `docker-compose.yml` (see `.env.example`) |
| `JWK_SET_URI` | `http://localhost:8082/.well-known/jwks.json` | Auth Service JWKS endpoint |
| `JWT_ISSUER` | empty | Optional expected `iss` claim |
| `AUTH_SERVICE_URL` | `http://auth-service:8082` | docker profile |
| `USER_SERVICE_URL` | `http://user-service:8081` | docker profile |
| `ORDER_SERVICE_URL` | `http://order-service:8083` | docker profile |
| `PAYMENT_SERVICE_URL` | `http://payment-service:8084` | docker profile |
| `GATEWAY_ADMIN_LOGIN` / `GATEWAY_ADMIN_PASSWORD` | — | Admin credentials used for profile creation during registration |

## Run

```bash
./mvnw spring-boot:run     # profile local
./mvnw test                # JWKS validator, JWT filter and context tests

# full platform from this directory (copy .env.example to .env and set DB_PASSWORD / ADMIN_PASSWORD)
docker compose up --build  # starts all databases, Kafka, Redis and all services
```

Health: `http://localhost:8080/actuator/health`
Routes: `http://localhost:8080/actuator/gateway/routes`

For a Kubernetes (Minikube) deployment see `../k8s/README.md`.

## CI and security

GitHub Actions (`.github/workflows/ci.yml`) builds and tests the service and
builds the Docker image. CodeQL static analysis runs in
`.github/workflows/codeql.yml`, Trivy scans Docker/Compose configuration in
`.github/workflows/trivy.yml`, and Dependabot keeps Maven, Docker and GitHub
Actions dependencies updated (`.github/dependabot.yml`).
