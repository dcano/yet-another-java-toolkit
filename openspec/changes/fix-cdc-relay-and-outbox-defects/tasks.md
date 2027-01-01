# Tasks

## 1. Run integration tests in the build

- [ ] 1.1 Configure `maven-failsafe-plugin` in the root `pom.xml` with the `integration-test` and `verify` goals; verify that `./mvnw clean verify` now runs `OutboxJpaIT` and `MessagePublisherRabbitMqIT`. `OutboxJpaIT` is expected to fail until group 2 is done

## 2. Outbox persistence

- [ ] 2.1 Put valid JSON in the metadata field of the `OutboxMessages` fixture, and run `OutboxJpaIT` without a surrounding test transaction; verify it fails with the JSON mapper error
- [ ] 2.2 Map the `metadata` and `payload` columns of the outbox entity as text with a cast to `jsonb` on write; verify `OutboxJpaIT` stores a message and reads it back with its payload, and that no Jackson 2 databind is on that module's test classpath
- [ ] 2.3 Make `OutboxCleanerJpa.deleteByUuid` transactional; verify both delete tests in `OutboxJpaIT` pass without a surrounding transaction

## 3. CDC runtime

- [ ] 3.1 Add Testcontainers, for PostgreSQL and RabbitMQ, and Awaitility as test dependencies of `toolkit-state-propagation-debezium-runtime`; verify the module builds
- [ ] 3.2 Write an integration test that applies the outbox migrations, starts the real application, and inserts a row; assert that the message reaches a bound queue and the row is gone. Verify it fails with the missing `OutboxCleaner` bean
- [ ] 3.3 Declare the `OutboxCleaner` bean in the runtime and limit entity and repository scanning to the outbox persistence package; verify the test from 3.2 passes
- [ ] 3.4 Extend the test with a restart: stop the application, insert a row, and start it again on the same database. Assert that the offline row is published and earlier events are not. Verify it fails because the offset table already exists
- [ ] 3.5 Set the schema on the offset store connection, use the unqualified table name, and move to the current Debezium property names; verify the restart test passes and the log has no "deprecated config option" warnings
- [ ] 3.6 Add a case where the outbox already has rows before the first start; verify those rows are not published and later ones are
- [ ] 3.7 Document in `README.md` the database privileges the runtime needs, where it stores its position, and that a first start skips existing rows; verify the text against the integration test setup

## 4. Confirmed delivery

- [ ] 4.1 Extend the runtime integration test with a missing exchange and with a full queue that rejects messages; assert that the row stays in the outbox. Verify both cases fail because the row is deleted
- [ ] 4.2 Wait for the publisher confirm in `MessagePublisherRabbitMq` when the connection uses confirms, and treat a refusal or a timeout as an error; verify in `MessagePublisherRabbitMqIT`, including that publishing without confirms still works
- [ ] 4.3 Turn confirms on in the runtime configuration; verify the cases from 4.1 pass, and that the event is delivered once the cause is removed and the runtime restarted
- [ ] 4.4 Document in `README.md` that `CDC_SERVICE_NAME` must equal the application name of the producing service, that the relay stops at an event it cannot deliver, and how to recover; verify the recovery steps against the test from 4.3

## 5. Health

- [ ] 5.1 Record in `DebeziumMessageRelay` whether the engine is running and the error that stopped it, and log that error; verify with a unit test
- [ ] 5.2 Add a health indicator to the runtime; verify in the integration test that `/actuator/health` is `UP` while relaying, and stays `DOWN` after the broker was unavailable and has come back
- [ ] 5.3 Document the health check in `README.md`, including that it is not part of the liveness group; verify by calling the documented address

## 6. Integration check

- [ ] 6.1 Run `./mvnw clean verify` from a clean checkout; verify that every module passes and the Failsafe report lists the outbox, RabbitMQ, and CDC runtime integration tests

## Workflow follow-up

- Release as 2.1.1 and add its entry to the changelog, stating that the v2.1.0 CDC runtime does not start.
- Archive this change, then start `harden-command-handling`.
