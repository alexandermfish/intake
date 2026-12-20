# Intake handoff

**18 December 2026 · Four of six demo tickets complete.** Intake can serve discovery and public keys on a manually configured private VPS. It is not ready to handle real users. No VPS deployment has been verified.

## Last work

Module 1 coaching is in progress. JVM startup is signed off in [KNOWLEDGE.md](KNOWLEDGE.md). Resume with missing JDBC driver versus refused connection. The existing JAR contained PostgreSQL and Flyway PostgreSQL with no JUnit, Spring Boot Test or TestClients.class matches. No rebuild, test run or deployment this session.

The latest code on `codex/intake-oidc-clients` is `2cfb6bf`. It added the OIDC issuer and two test clients. The branch was pushed. Check which revision you intend to deploy before building from another branch.

The last clean Maven verification passed 13 integration tests on Java 25 and a temporary PostgreSQL 17 server. The packaged JAR excluded the test clients and member fixture. Docker Compose was not exercised. The redirect tests do not prove a complete two-app browser login.

The [learning guidance](LEARNING.md) and [agent instructions](AGENTS.md) explain when to pause for teaching.

## Ticket map

| Ticket | Status | What it covers |
| --- | --- | --- |
| [INT-001](tickets/INT-001.md) | Done | Java 25 build, PostgreSQL test setup and Flyway schema |
| [INT-002](tickets/INT-002.md) | Done | Email and password authentication with a stable UUID and disposable test member |
| [INT-003](tickets/INT-003.md) | Done | Pinned HTTPS issuer, discovery, public keys and protected form login |
| [INT-004](tickets/INT-004.md) | Done | Two test-only clients with separate callbacks, cookies and S256 PKCE |
| [INT-005](tickets/INT-005.md) | Open | Verify one login across both apps, then repeat after restart with the same account and key |
| [INT-006](tickets/INT-006.md) | Open | Issue API-specific access tokens and test audience, token type, expiry and scope rejection |

## Deployment assessment

### Private VPS smoke test

The executable JAR can run directly on Java 25. There is no production container definition. The existing [Compose file](compose.yaml) runs only test PostgreSQL and discards its data on shutdown.

| Requirement | What the operator supplies or verifies |
| --- | --- |
| Host | A verified build, a Java 25 runtime and a supervised process. Confirm available ports and existing proxy configuration first. |
| Database | Persistent private PostgreSQL, an Intake database and a role allowed to apply migrations. Set the three datasource variables in the [README](README.md). Flyway creates the tables. |
| Identity | Set `INTAKE_ISSUER` to the external HTTPS URL ending in `/auth`. Provide `INTAKE_KEYSTORE` and `INTAKE_PASSWORD` for a persistent PKCS12 store with RSA alias `signing`. Back it up with the database and configuration. |
| Network | DNS and a trusted TLS certificate. Preserve `/auth` through the proxy. Restrict the smoke test to trusted callers and keep the backend and database ports private. |
| Evidence | Fetch `/auth/.well-known/openid-configuration` through the proxy, compare the issuer exactly and follow `jwks_uri`. Check the public key fingerprint survives a restart. |

### Real sign-in and production use

The release starts without any client registrations or account setup flow. The two remaining tickets complete the demo using fixtures. They do not provision real users or clients.

The [Intake specification](01-intake.md#first-implementation-sequence) covers the wider work without separate tickets. It includes first-admin bootstrap and member invitations, private client provisioning, machine credentials, durable authorisations, session and refresh revocation, account disablement and recovery, and signing key rotation. Operational gaps include rate limiting, identity audit, readiness checks and a tested backup, restore and rollback procedure.

## Optional directions

- For evidence that sign-in works, the browser proof in INT-005 addresses the largest untested part of the existing flow.
- For deployment practice, a private JAR smoke test isolates runtime and proxy issues. A Docker exercise adds image building, networking and persistent storage to the same experiment.

No direction has been selected.
