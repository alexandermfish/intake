# Viceroy · Master project specification

**Draft 0.1 · 16 December 2026 · Implementation order starts with Intake**

A person decides which distractions to restrict on their home network. A buddy can give them time. When they choose to spend it, Viceroy asks Quartermaster to open a particular resource on a particular device. The router closes access on time even if the server goes offline. The person needs only a browser.

The first complete demonstration is a ten-minute purchase. The first engineering milestone is much smaller. Sign in once and prove that two independent applications recognise the same person.

## The four projects

| Project | Question it answers | Authoritative records | Runtime |
| --- | --- | --- | --- |
| Intake | Who signed in, and which client is calling? | Users, credentials, sessions, registered clients, consent | Java 25, Spring Boot |
| Quartermaster · qm | Which device may reach which resource, and until when? | Networks, device links, resource definitions, restrictions, grants, desired state and reported results | Java 25, Spring Boot |
| Quartermaster Agent · qm-agent | What is actually installed on this router? | Local observations, last good baseline, applied revision and unacknowledged evidence | Rust, OpenWrt |
| Viceroy | What have I earned, and what can I spend? | Buddy relationships, pricing, ledger, holds, purchases and the user interface | Java 25, Spring Boot |

The internal codename for the whole ecosystem is `frick`, short for *friction*. Viceroy remains the public name of the time bank and the installable suite. **Intake** is the chosen identity project name. It needs no separate hostname. Bureau can later register as a client. It has no part in running this suite.

Each project can have its own repository, build, tests, migrations and release. Keep the distribution manifest with Viceroy initially. The manifest pins compatible versions and contains no business logic. These five documents travel together. The master sets boundaries, and the service that provides an interface owns its exact contract.

## Product decisions and working assumptions

Keep the self-hosted server bundle, outbound router connection, persistent restrictions, local expiry, browser-only experience and buddy-first time bank. Keep Kafka out of the first installation. The [existing product philosophy](https://github.com/alexandermfish/viceroy/blob/HEAD/docs/PHILOSOPHY.md) and [roadmap](https://github.com/alexandermfish/viceroy/blob/HEAD/docs/ROADMAP.md) carry forward. QM now owns the enforceable access grant. Viceroy retains the purchase record and the grant reference. The following choices are proposed defaults for the first release and can change independently.

| Choice | Reason and consequence |
| --- | --- |
| One installation, one trusted issuer, one active router per network | Installation stays small. A household can still have several users and devices. |
| One explicit device per purchase | The buyer sees what will open. A shared TV opens for everyone using that TV. |
| Whole minutes in the UI, integer seconds in the ledger and grants | Ten minutes costs 600 credits measured in seconds at the initial 1:1 price. Templar can remain a display name. |
| Fixed elapsed window from QM acceptance | No traffic surveillance or pause detection. A small setup delay consumes part of the window. Show the exact end time before claiming success. |
| Full charge on timely verified installation, full release if unconfirmed by the resolution deadline | A lost receipt can yield some free access. The user never pays for an unconfirmed installation. Record this exposure. |
| Voluntary household controls | Router enforcement covers the configured path and destinations only. It cannot identify attention, isolate a URL path such as Shorts, or control mobile data. |

## One purchase, end to end

A buddy allocates 15 minutes. The buyer selects a restricted test site on their phone and buys 10 minutes. The laptop stays restricted. The timestamps below are UTC.

| Time | Event | What the user sees |
| --- | --- | --- |
| 12:00:00 | Viceroy commits a 600-second hold and a durable request for QM. | 5 min available, 10 min pending |
| 12:00:01 | QM accepts once, fixes expiry at 12:10:01 and sends revision 42. | Waiting for router |
| 12:00:02 | The agent applies the exemption, reads it back and acknowledges the grant. | QM records installation evidence |
| 12:00:03 | Viceroy reads that evidence and captures the hold once. | 5 min available, open until 12:10:01 |
| 12:03:00 | The server connection drops. | Last confirmation time and offline status when known |
| 12:10:01 | The router's timed exemption ends without a server message. | The deadline has passed. Live router status may still be unknown. |
| Reconnect | QM reconciles the full snapshot and latest report. | Expired, one debit, no new window |

A request accepted by QM is an instruction. A router receipt confirms a local rule. Only a traffic test proves that a particular destination was reachable or blocked. Keep these three facts separate in APIs and UI.

## Build order and exit criteria

| Stage | Deliverable | Required demonstration before advancing |
| --- | --- | --- |
| 1 · Intake | One issuer, bootstrap, login, stable subject, client credentials and validation fixtures | Two tiny consumers agree on identity. A token for one API fails at the other. Disable and restart tests pass. Stop identity work here. |
| 2 · QM | Real authentication, network, device, one blocked resource, manual grant and a simulated agent | Duplicate submissions create one window. An old report cannot mark a newer policy applied. No wallet exists yet. |
| 3 · qm-agent | Replace the simulator with one supported OpenWrt router | Show a blocked test domain, timed exemption, unaffected second device and offline expiry on live traffic. Record limitations. |
| 4 · Viceroy | Web UI, buddy allocation, statement, hold, purchase and recovery | Run the example above and repeat with lost replies, duplicate requests and a restarted service. |
| 5 · Distribution | Versioned server package plus matching router package | A second person completes a fresh install, pairs the router and repeats the example without editing firewall rules. |
| 6 · Events | Optional Kafka profile and a rebuildable activity history | Replaying duplicate and reordered events changes neither ledger balances nor access. The default install still works. |

**Why start with Intake?** Both applications need a durable person ID, login, token verification and a machine identity. Implementing them once avoids migrating local users and replacing two temporary login systems. Cut the work off at the stage 1 tests. A short router feasibility test with a controlled domain can run alongside this stage. It needs no user database or purchase flow.

## Contract map

| Caller → provider | Interface | Failure rule |
| --- | --- | --- |
| Browser via Viceroy or QM admin → Intake | OIDC authorisation code with PKCE under /auth | No new login if unavailable. Display the problem without creating local accounts. |
| Viceroy backend → Intake | Client credentials for the private QM API | Keep credentials on the server. Acquire a new token for retries. |
| Viceroy backend → QM | Target discovery, device claims, grant submission and lookup under /v1 | Use the saved purchase ID across restarts. An HTTP timeout leaves the outcome unknown. |
| qm-agent → QM | One-time pairing over HTTPS, outbound WSS, protocol qm.v1 | Reconnect with backoff and request current state. No inbound router port. |
| Viceroy → QM, later QM events → Viceroy | Viceroy polls QM for evidence initially. Later events can wake the same reconciler. | Deadlines and accounting never depend on broker delivery. |

### Shared conventions

- Use opaque UUIDs for entity IDs. The identity key is the configured issuer and immutable user subject. A single-issuer installation can persist the UUID alone if it pins the issuer. Never join by email, username, MAC or IP.
- Use RFC 3339 UTC timestamps with a Z suffix. A window includes its start and excludes its end. Durations are positive integer seconds. Servers use a clock abstraction for deterministic tests.
- JSON uses camelCase. Unknown additive fields are tolerated. Unknown protocol versions or policy operations fail explicitly. Document breaking changes behind a new API or wire version.
- For application POST retries, require an Idempotency-Key scoped to caller, operation and acting user. Store the normalised request fingerprint and result atomically. Return the original resource on identical replay and 409 on conflicting reuse. Retain permanent domain uniqueness for purchases, grants and ledger effects. OAuth and pairing use their own one-use semantics.
- Application failures include code, requestId and retryable. Use 400 for malformed input, 401 for invalid credentials, 403 for insufficient authority, 404 for missing or hidden objects, 409 for state conflicts and 503 for temporary dependency failure. Carry a correlation ID through logs. Exclude secrets and browsing histories.
- Each service commits only to its own database. Persist outgoing work with the state change. A retrying worker can repeat delivery after a crash. A receiving service deduplicates before changing state. No shared table, cross-database foreign key or distributed transaction.

## Install and operate

The distribution should offer a server archive with a Compose manifest, setup command, configuration template, migrations, compatibility matrix and upgrade notes. The operator supplies one HTTPS origin and persistent storage. Setup generates separate secrets and database roles, registers clients, pins the issuer and creates a one-time bootstrap path. Run Intake, QM, Viceroy, a reverse proxy and a single PostgreSQL instance with three private databases. Keep the broker optional.

| Public route | Destination |
| --- | --- |
| / and /api/v1/* | Viceroy pages and browser API |
| /auth/* | Intake login, discovery and protocol endpoints |
| /qm/admin/* | QM operator interface with its own authenticated session |
| /qm/agent/v1/* | QM pairing and WebSocket routes |

Keep service APIs and database ports internal. Route browser requests for restriction setup through Viceroy. QM remains authoritative for the policy. Give each browser application separate session cookies and CSRF protection. The agent package installs separately on compatible OpenWrt hardware. Enter the server origin and pairing code, approve the network, claim a discovered device and run the test restriction. No extension, phone app, manual firewall edit or port forwarding on the home router.

Expose liveness and dependency readiness separately. Monitor agent heartbeat age, desired/applied revision gap, pending holds by age, unconfirmed grants and failed deliveries. Include the purchase, grant, revision and agent IDs in diagnostic views. Back up the databases, issuer key material and deployment configuration together. After a restore, pause purchases, reconcile outstanding holds and router revisions, then resume. Never replay an expired exemption or silently reset an agent's revision counter.

## Event learning track

After the HTTP path works, publish grant lifecycle events from QM and purchase outcomes from Viceroy using transactional outboxes. Start with a read-only history projection in Viceroy. Key by aggregate ID. Include eventId, type, schemaVersion, aggregateId, aggregateVersion, occurredAt, correlationId and payload. Consumers persist processed IDs with projection writes, ignore stale versions and reload authoritative state on a gap. Test broker downtime, redelivery after a crash and a clean projection rebuild. The broker remains outside login, debit decisions and router timers.

## Release evidence

Keep an automated clean-install test, the five failure traces in the Viceroy spec, a real-router test report and an upgrade/rollback rehearsal with each release. The release is incomplete if an offline router can extend a window, an unrelated device opens, a duplicate request costs twice, or a user needs client software. Document any gaps in domain coverage beside the resource the user selects.
