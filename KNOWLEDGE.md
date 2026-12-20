# Intake knowledge checklist

Track demonstrated understanding against the [learning plan](LEARNING.md). Add a short note beside each checked item describing the evidence.

- [ ] Maven lifecycle, dependency scopes and executable JARs
  - 18 Dec 2026 — Predicted packaging before database-dependent verification fails and explained why release needs verification. Predicted PostgreSQL and no test libraries among the JAR matches. Agent confirmed by archive inspection.
- [x] JVM startup and runtime requirements
  - 18 Dec 2026 — Explained why the host needs Java but can omit Maven. Distinguished a missing Java command from incompatible bytecode and recognised that Spring is already executing when a database connection attempt fails.
  - Next question — How far does startup get with a missing JDBC driver versus a refused connection?
- [ ] Spring configuration, dependency injection and security filters
- [ ] Docker builds, images and container lifecycle
- [ ] Compose networking and persistent storage
- [ ] HTTPS, proxy routing and issuer configuration
- [ ] OIDC flows, sessions and token validation
- [ ] Signing key rotation and verifier caches
- [ ] VPS deployment and rollback
- [ ] Traces, spans and log correlation
- [ ] Backup restoration and identity continuity
