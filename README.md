# Intake

Intake authenticates members by normalised login and uses the stored UUID as their identity. The disposable member exists only in integration tests. OIDC is the [next ticket](tickets/INT-003.md).

## Run the integration tests

Install JDK 25 and Docker Compose v2. The Maven wrapper downloads Maven on first use.

```sh
docker compose --profile test up -d --wait
./mvnw clean verify
docker compose --profile test down
```

The test database listens on loopback port 55432 and loses its data when the container stops. Run the teardown command even if verification fails. Failsafe writes results to `target/failsafe-reports`.

To run the application separately, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` for a private PostgreSQL database, then run `./mvnw spring-boot:run`. Flyway applies migrations on startup. The Compose credentials are for tests only.
