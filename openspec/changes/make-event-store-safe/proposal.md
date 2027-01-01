# Proposal

## Why

The event store accepts conflicting writes, ignores the service's transactions, and mixes the events of different tenants. It was reported in `_docs/toolkit-change-proposals.md` (item 9), and every claim was reproduced against PostgreSQL. A service that uses it can lose or corrupt the history of an aggregate without any error.

## What Changes

- Number the events of a new aggregate 0, 1, 2 and so on. Today they all get version 0.
- **BREAKING** Store each version of an aggregate once, and report a conflict with its own error. Existing duplicates must be repaired before the upgrade.
- **BREAKING** Write and read through the service's current transaction and connection pool, instead of one connection kept for the life of the application. The constructor that takes a connection is removed.
- **BREAKING** Require the tenant when reading events.
- Restore the aggregate type, aggregate ID, and version of events when they are read.

## Capabilities

### New Capabilities

- `event-store`: how the events of an aggregate are numbered, stored, and read back.

### Modified Capabilities

None.

## Impact

- `toolkit-core`: version calculation in `Entity`, and the `EventStore` interface.
- `toolkit-event-store-jdbc-postgres`: implementation, one migration, and tests.
- `toolkit-autoconfiguration`: creation of the event store.
- Services that read from the event store must pass the tenant, and must check their data for duplicates first.
- Should be its own major release, 4.0.0, after the platform upgrade. The product that reported it does not use the event store.
- Depends on `harden-command-handling`, which makes stored events keep their ID, date, and tenant when they are read.
