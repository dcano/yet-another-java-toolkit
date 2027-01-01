# outbox-relay Specification

## Purpose

Relays events written to the outbox table to the message broker, keeps the table from growing without limit, and resumes after a restart without publishing already relayed events again.

## Requirements

### Requirement: Relayed rows are deleted
The relay SHALL delete an outbox row after the message for that row has been published successfully.

#### Scenario: Successful publish
- **WHEN** an outbox row is captured and its message is published
- **THEN** the row with that identifier no longer exists in the outbox table

### Requirement: Rows survive a failed publish
The relay SHALL NOT delete an outbox row when publishing its message fails, so that the event is not lost.

#### Scenario: Broker unavailable
- **WHEN** publishing the message for an outbox row fails with an error
- **THEN** the row remains in the outbox table

### Requirement: Cleanup is idempotent
Deleting an outbox row that no longer exists SHALL succeed without an error, so that the same change can be delivered more than once.

#### Scenario: Row already deleted
- **WHEN** the relay cleans up a row that is no longer in the table
- **THEN** no error is raised
- **AND** the relay goes on to the next event

### Requirement: Only new rows are relayed
The relay SHALL publish messages for inserted outbox rows only. Updates and deletions in the outbox table, including its own cleanup, SHALL NOT produce messages.

#### Scenario: Cleanup of a relayed row
- **WHEN** the relay deletes a row after publishing it
- **THEN** the deletion produces no message

### Requirement: Existing rows are not replayed on a cold start
When the relay starts without a stored position, it SHALL begin with changes made from that moment on and SHALL NOT publish rows already in the outbox table.

#### Scenario: First start with a populated outbox
- **WHEN** the relay starts with no stored position and the outbox table already contains rows
- **THEN** none of those rows are published
- **AND** rows inserted afterwards are published

### Requirement: Relay position survives restarts
The CDC runtime SHALL store its position in the source database and resume from it after a restart.

#### Scenario: Restart with a stored position
- **WHEN** the runtime stops after relaying events, more rows are inserted, and the runtime starts again
- **THEN** the rows inserted while it was stopped are published
- **AND** events relayed before the restart are not published again
