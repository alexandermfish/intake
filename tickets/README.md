# Intake · Basic Java demo

Run one ticket at a time. **Ticket 5 finishes the [first implementation ticket](../01-intake.md#first-implementation-ticket).** Ticket 6 adds the wrong-audience check from the first demonstration. Stop there. The remaining [stage 1 work](../MASTER.md#build-order-and-exit-criteria), including bootstrap, machine credentials and account lifecycle, stays in the specs.

- [x] [INT-001](INT-001.md) Build Intake and connect PostgreSQL
- [x] [INT-002](INT-002.md) Authenticate one disposable member
- [ ] [INT-003](INT-003.md) Publish the OIDC issuer and public keys
- [ ] [INT-004](INT-004.md) Connect two test browser clients
- [ ] [INT-005](INT-005.md) Prove single sign-on across a restart
- [ ] [INT-006](INT-006.md) Reject tokens sent to the wrong API

## Prompt for a coding model

> Implement only INT-001 from tickets/. Read the ticket, this README and its linked spec section. Confirm its prerequisite works first. Add the named test and run the suite. Report changes, results and blocked checks, then stop.

Replace the ID for each run. Use Spring’s protocol and cryptography support. Keep fixtures under `src/test`. Never log passwords, codes, cookies or tokens.

## Test clients

Local defaults use `https://localhost:9443/auth` for Intake. Give all three servers distinct Secure, HttpOnly, SameSite=Lax cookies. Both clients request `openid profile` plus their API scope.

| Client | Exact callback | API audience | API scope |
| --- | --- | --- | --- |
| `viceroy-web` | `https://localhost:9444/login/oauth2/code/viceroy-web` | `viceroy-api` | `account:read` |
| `qm-admin` | `https://localhost:9445/login/oauth2/code/qm-admin` | `qm-api` | `qm:admin` |

## Verification

Use JDK 25 and the isolated Compose database. From ticket 5 onward install the documented headless browser first.

```sh
docker compose --profile test up -d --wait
./mvnw clean verify
docker compose --profile test down
```
