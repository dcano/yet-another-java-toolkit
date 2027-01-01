# Proposal

> Backfilled from `_specs/outbox-cleanup-after-relay.md`. No plan file was ever written for this feature, so design.md and tasks.md are reconstructed from the answered open questions in that spec and from the shipped code.
> Shipped in v2.1.0 through PR #5 (commit `9c8b712`).
>
> **Three defects in the shipped code were confirmed during this backfill.** The requirements below describe the intended behavior. See "Known defects" in design.md.

## Why

Relayed rows were never removed from the outbox, so the table grew without limit. The relay also kept its position in memory, so a restart could take a fresh snapshot of the whole table and publish every historical event again, making consumers reprocess events they had already handled.

## What Changes

- Delete each outbox row once its message has been published.
- Stop the CDC connector from taking an initial snapshot of the outbox table.
- Store the relay's position in the source database instead of in memory.
- Give the CDC runtime its own connection to the source database for deleting rows and storing offsets, so its database user now needs write access to `outbox_schema`.

## Capabilities

### New Capabilities

- `outbox-relay`: how committed outbox rows are captured, relayed, cleaned up, and resumed after a restart.

### Modified Capabilities

None. `amqp-publishing` still governs how messages are addressed and formatted.

## Impact

- `toolkit-core`: new `OutboxCleaner` port.
- `toolkit-outbox-jpa-postgres`: adapter that deletes a row by its identifier.
- `toolkit-cdc-debezium-postgres`: deletes after publishing, and changes the connector's snapshot mode.
- `toolkit-state-propagation-debezium-runtime`: depends on the outbox module and configures a data source and database-backed offsets.
