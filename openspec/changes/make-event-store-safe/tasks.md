# Tasks

Start after `harden-command-handling` is released.

## 1. Version numbering

- [ ] 1.1 Correct the version calculation in `Entity.record`; verify with unit tests for a new aggregate and for one rebuilt with an existing version

## 2. Connections and transactions

- [ ] 2.1 Get the connection from Spring for each call, and remove the connection constructor and `Closeable`; verify with integration tests that a rollback removes the events and that reads work after the server drops all connections
- [ ] 2.2 Open a local transaction for an append when none is active; verify that a batch with one rejected event stores nothing
- [ ] 2.3 Adapt `ToolkitAutoconfiguration`; verify that a service using JPA saves an entity and its events together, or neither

## 3. Unique versions

- [ ] 3.1 Add a migration with the unique index; verify on PostgreSQL 14 and the latest version that it rejects a repeated version with and without a tenant, and accepts the same aggregate ID in two tenants
- [ ] 3.2 Compare the query plan for reads with and without the old index, and drop the old one if the new one is used; verify with `EXPLAIN`
- [ ] 3.3 Raise a concurrency error when the index rejects an event; verify with two concurrent writers, and verify that a repeated event ID still raises the general error
- [ ] 3.4 Document in `README.md` the queries that find and repair duplicates; verify them on data written by version 2.1.0 that includes events with the same date, and that the migration then succeeds

## 4. Reading

- [ ] 4.1 Add the tenant to `EventStore.retrieveEventsFor`; verify that two tenants with the same aggregate ID each get only their own events, and that a null tenant returns only events without one
- [ ] 4.2 Restore aggregate type, ID, and version; verify by comparing every value of an event before and after storing it, for both supported event class shapes
- [ ] 4.3 Replace the assertion in `EventStoreJdbcPostgresTest` that never checks anything (`assertThat(...)` without a condition); verify that it fails if the events differ
- [ ] 4.4 Document in `README.md` how to rebuild an aggregate with the right version and how to handle a conflict; verify the example against a test

## 5. Integration check

- [ ] 5.1 Run `./mvnw clean verify` from a clean checkout; verify that all modules pass

## Workflow follow-up

- Release as 4.0.0, with the check for duplicates as the first item under Breaking Changes.
- Update `state-propagation-debezium`, which reads from the event store in two repositories.
