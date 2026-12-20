# Learning to deploy Intake

**Goal** — Build Intake from source, deploy it on a VPS, explain a request from the browser to PostgreSQL, then recover the installation after a failed release.

The first deployment is a **private HTTPS smoke test**. A working discovery document proves the issuer is reachable. Real sign-in also needs a provisioned account and registered client. Those currently exist only in tests. Keep them there.

## How to teach this

When I ask to work through this plan, coach me. I write the files and run the commands. Only take over a task if I explicitly ask.

1. Pick the first unfinished module. Explain one concept using an Intake file. Ask one prediction question and wait.
2. Ask me to propose the next command or edit, the expected result and what it could change. Review my answer **before** telling me to run anything. If I get stuck, offer a hint first.
3. Wait for me to run that step and share redacted evidence. Ask me to explain any mismatch. Never ask for passwords, cookies, tokens, private keys or a whole environment dump.
4. Keep faults local and disposable. Before touching the VPS, establish what already runs there, what must stay available and how to undo the change.
5. Tick a module only when I can demonstrate its exit check. Record one line of evidence and the next question. Skip lectures on skills I can already demonstrate.

## Where to spend time

Start from scratch with Docker, Maven, packaging, the JVM at runtime and Spring. Refresh networking, authentication and deployment through real failures. Focus the operations and cryptography work on spans and key rotation. Assume confidence with Linux, Java programming, PostgreSQL, general operations and testing.

## The practical route

### 1. From Java source to a running process

Start with [pom.xml](pom.xml) and the Maven wrapper. Trace compilation, dependency scopes, packaging and verification. Compare the JDK used to build with what the JVM needs to launch the executable JAR. Find the entry point and bundled libraries.

**Exercise** — Predict which tests run at `test`, `package` and `verify`. Build and inspect the archive. Explain why the OAuth client fixture is absent. Try verification with the disposable database stopped and identify which phase fails.

- [ ] **Exit** — I can explain how a JAR can exist after a failed build, which result I would release, and how to tell a missing Java runtime from a Spring startup failure.

### 2. Follow Spring through startup

Trace [IntakeApplication](src/main/java/dev/intake/IntakeApplication.java) into component scanning, auto-configuration and dependency injection. Follow the password encoder, member service and authentication provider. Compare [runtime properties](src/main/resources/application.properties) with the [test profile](src/test/resources/application-test.properties).

**Exercise** — Draw the dependency chain from [IssuerConfiguration](src/main/java/dev/intake/IssuerConfiguration.java) to the signing key. Predict which settings come from the environment. Start locally with a missing keystore, locate the original cause in the exception chain, then correct the configuration using a disposable key.

- [ ] **Exit** — I can explain what Spring creates for me, how a request reaches the security filter chain, and why passing integration tests alone cannot configure a deployed process.

### 3. Build a Docker image I understand

Separate the image, the container process and the writable layer. Start with a locally built JAR. Write a Dockerfile and a build context exclusion file. Then try a multi-stage build and compare who supplies Java and Maven, cache reuse, image size and reproducibility.

**Exercise** — Change one Java file and predict which layers rebuild. Inspect the final image for build tools, secrets and test fixtures. Run as a non-root user. Stop the container and check the JVM receives the shutdown signal. Explain how much memory must remain available beyond the Java heap.

- [ ] **Exit** — I can rebuild and replace the container without losing anything important, and justify whether to build the JAR inside Docker or in CI.

### 4. Connect Intake, PostgreSQL and HTTPS

Review [compose.yaml](compose.yaml). Its database uses temporary storage and disposable credentials. Design a separate deployment configuration. Decide between existing PostgreSQL and a container with persistent storage. Compare a named volume for data with a read-only bind mount for the signing store.

**Exercise** — Draw the route from public DNS through TLS termination to `/auth`, then from Intake to PostgreSQL. Label each port and who can reach it. Break the JDBC hostname locally by using `localhost` inside Intake. Explain the failure, repair it and recreate both containers. Verify the data and public key fingerprint survive.

- [ ] **Exit** — I can explain service DNS, host port publishing, readiness and why the proxy must preserve `/auth`. Discovery reports the configured HTTPS issuer and PostgreSQL stays private.

### 5. Refresh OIDC and rehearse key rotation

Use [the two test clients](src/test/java/dev/intake/TestClients.java) and the [Intake contract](01-intake.md#protocol-surface). Sketch one code exchange. Label the browser redirects, server-side exchange, session cookies, state, nonce, PKCE verifier and token audiences. Predict the result of sending one client's ID token to the other.

**Exercise** — Distinguish the HTTPS certificate from the token signing key. On paper, schedule a change from key A to B. Include publication, cache refresh, activation, the lifetime of the last token signed by A, clock skew and retirement. Predict what a verifier sees during an issuer outage.

Intake currently loads one signer. Use a disposable verifier exercise for overlapping keys. Replacing the only keystore cannot demonstrate seamless rotation. Use [INT-005](tickets/INT-005.md) and [INT-006](tickets/INT-006.md) for the browser and API proofs when available.

- [ ] **Exit** — I can explain why restoring the original key differs from rotating it, and what software support is still needed before a live rotation.

### 6. Deploy, trace and recover

Inventory the VPS, proxy, DNS, container runtime and available memory. Choose an immutable image reference. Plan secret delivery, readiness checks, backups and rollback before deploying. Check whether the previous application version can read the migrated schema.

**Exercise** — Deploy the private smoke test. Verify discovery and public keys through the proxy. With temporary local tracing enabled, inspect a database-backed sign-in attempt. A trace groups related operations. A span records one timed operation with an ID and parent relationship. Find the HTTP and JDBC spans, compare their durations and correlate a log entry. Explain why browser redirects may start separate traces. Keep credentials and query strings out of telemetry.

**Final rehearsal** — On a disposable copy, break the next release, diagnose the failure, roll back the image and restore the database, signing store and configuration together. Compare the issuer, key fingerprint and stored member UUID with the originals. Repeat independently using only my own runbook.

- [ ] **Exit** — I can distinguish proxy, application and database failures, explain the slowest part of a trace, and demonstrate a working restore. I can name the remaining blockers to real user sign-in.

## Start here

Open [pom.xml](pom.xml) and find Surefire and Failsafe. **If Maven packages Intake successfully while PostgreSQL is offline, what do you predict will happen during verification, and which lines support your prediction?**
