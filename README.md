# Intake

Intake authenticates members by email address and password and uses the stored UUID as their identity. The disposable member exists only in integration tests. OIDC is the [next ticket](tickets/INT-003.md).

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
