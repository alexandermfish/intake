# Intake

Intake authenticates members by email address and password and uses the stored UUID as their identity. The disposable member exists only in integration tests. Intake publishes OIDC discovery at `/auth/.well-known/openid-configuration`. Browser clients are registered only in tests.

## Database migrations

Apply schema changes through Flyway, not by replaying SQL files directly. Flyway records each version once, so restarting against an up-to-date database runs no migrations. Add a new version for every change; never edit an applied migration. Hibernate validates the schema without modifying it.

Before upgrading from V1, replace any username-only values in `account.normalised_login` with the members’ unique, lowercase email addresses. V2 renames the column to `email` and rejects non-email logins.

## Run the integration tests

Install JDK 25 and Docker Compose v2. The Maven wrapper downloads Maven on first use.

```sh
docker compose --profile test up -d --wait
./mvnw clean verify
docker compose --profile test down
```

The test database listens on loopback port 55432 and loses its data when the container stops. Run the teardown command even if verification fails. Failsafe writes results to `target/failsafe-reports`.

To run the application separately, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` for a private PostgreSQL database, then run `./mvnw spring-boot:run`. Flyway applies migrations on startup. The Compose credentials are for tests only.

## Issuer configuration

Set these values before starting Intake outside tests.

- `INTAKE_ISSUER` is the public HTTPS issuer, for example `https://home.example/auth`. Preserve the path when proxying. Terminate TLS at the proxy or configure Spring Boot HTTPS directly.
- `INTAKE_KEYSTORE` is the filesystem path to a protected PKCS12 keystore with an RSA private key of at least 2048 bits under alias `signing`.
- `INTAKE_PASSWORD` unlocks both the store and the private key. Supply it through private deployment configuration.

Keep the signing store across restarts. The public key thumbprint determines the key ID. Intake refuses to start without the key.

Integration tests use temporary keystores and loopback HTTPS ports 9443 (Intake), 9444 (Viceroy) and 9445 (QM). Both test clients keep credentials and tokens server-side. Their protected `/whoami` responses contain only `iss`, `sub` and `clientId`.
