# Tasks

Start after group 1 of `fix-cdc-relay-and-outbox-defects`, which makes the build run integration tests.

## 1. Transactions

- [ ] 1.1 Add `toolkit-tx-spring` as a test dependency of `toolkit-outbox-jpa-postgres`, and write an integration test with the real bus, aspect, outbox, and transaction adapter that runs a failing command and then a valid one on the same thread; verify it fails because the events of the failed command are published
- [ ] 1.2 Begin and commit outside the `try` in the transactional decorator, roll back on any `Throwable`, and attach a rollback error as suppressed; verify with unit tests for a handler error, a failed begin, a failed commit, and a failed rollback
- [ ] 1.3 Clear the adapter's per-thread status before it commits or rolls back, and refuse a second `begin()` on the same thread; verify with unit tests in `toolkit-tx-spring`
- [ ] 1.4 Add a constructor that takes the isolation level and timeout; verify that the defaults are unchanged and that custom values reach the platform transaction manager
- [ ] 1.5 Add integration cases for a handler that throws an `Error` and for two commands that change the same record; verify the next command is saved and the caller receives `CannotAcquireLockException`

## 2. Event buffer

- [ ] 2.1 Discard the buffer when a command starts and when it fails, with a warning when a starting command drops events; verify the test from 1.1 passes, and add a case for a save outside a command
- [ ] 2.2 Append events only when the annotated method returns normally; verify with a case where the handler catches a failed save

## 3. Dispatching

- [ ] 3.1 Reject unknown commands and duplicate handlers with the same exception types as the query bus; verify with unit tests in `CommandBusInProcessTest`
- [ ] 3.2 Reject nested commands before a transaction is opened; verify with an integration case that the first command is rolled back and the next one is saved
- [ ] 3.3 Describe in `README.md` what callers receive on failure, that nested commands are rejected, and how to choose isolation and timeout; verify each statement against a test from groups 1 to 3

## 4. Event metadata

- [ ] 4.1 Set the correlation ID before publishing, accept an empty buffer, and remove the unused decorator; verify with an integration case that every outbox row has the command's identifier, and that a command without events succeeds
- [ ] 4.2 Send the `cloudEvents_correlationid` header; verify in `MessagePublisherRabbitMqIT` with and without a correlation ID
- [ ] 4.3 Make the identity fields of `DomainEventPayload` readable from JSON with any mapper; verify with converter tests for both event class shapes, and that the JSON written for an event is unchanged
- [ ] 4.4 Document the correlation header and the two supported event class shapes in the `README.md` section on consuming events; verify the examples match the classes used in the tests of 4.3

## 5. Integration check

- [ ] 5.1 Run `./mvnw clean verify` from a clean checkout; verify that all modules pass and the Failsafe report includes the new command handling test

## Workflow follow-up

- Release as 2.2.0. List the errors that callers now receive, and the event identity fix, in the changelog.
- Tell the product that reported items 1 to 5.
