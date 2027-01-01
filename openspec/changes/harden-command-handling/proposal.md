# Proposal

## Why

When a command fails, the command bus can publish events for changes that were never saved, and it can leave a transaction open so that the next command reports success and saves nothing. Another product reported this in `_docs/toolkit-change-proposals.md` (items 1 to 5) and needs it fixed before building on the toolkit. Every reported case was reproduced against PostgreSQL.

Consumers are also affected: messages never carry the correlation ID, and since v1.0.0 some event classes silently get a new event ID when they are read back.

## What Changes

- Discard the events of a failed command instead of leaving them for the next command on the same thread.
- Ignore, with a warning, events that were appended outside any command.
- End the transaction whatever the handler throws, and give the caller the original error.
- Reject a command pushed from inside another command's handler. It already fails today, with a `NullPointerException` and a transaction left open.
- Reject commands that have no handler, and refuse to start with two handlers for the same command. Both are silently accepted today.
- Set the correlation ID on every event, and send it to consumers.
- Keep the event ID, date, and tenant when an event is read back from JSON.
- Let services choose the transaction isolation level and timeout.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `command-bus`: adds requirements for failure handling, handler lookup, nested commands, correlation, and transaction settings. Until now the spec covered only timing and replacement.
- `amqp-publishing`: adds the correlation ID to published messages.
- `amqp-consumption`: adds the requirement that deserialized events keep their identity.

## Impact

- `toolkit-core`: command bus, two of its decorators, the event appender and its aspect, and `DomainEventPayload`.
- `toolkit-tx-spring`: transaction manager adapter.
- `toolkit-message-publisher-rabbitmq`: one more message header.
- No existing method signature changes. Behavior does: errors that were hidden now reach callers, so services should review their error handling before upgrading.
- Can ship as 2.2.0 on Spring Boot 4.0. The same fixes gave the same results on 4.2.1.
- Needs the integration test setup from `fix-cdc-relay-and-outbox-defects`.
