# Design

## Context

The relay reads the outbox table through PostgreSQL logical replication with an embedded Debezium engine, and publishes each row to RabbitMQ. Its offsets were held in memory. The CDC module must not depend on the JPA outbox module at compile time. See proposal.md for the motivation.

## Goals / Non-Goals

**Goals:**

- Remove a row only after its message has been published.
- Make a restart, with or without a stored position, safe for consumers.

**Non-Goals:**

- Keeping relayed rows for auditing.
- Batched or deferred deletion.

## Decisions

**Delete synchronously, right after publishing.** It is the simplest order that never deletes an unpublished row. Batching would improve throughput but was not needed.

**Define the cleanup as a port in `toolkit-core`.** The CDC module calls `OutboxCleaner`, and the JPA module implements it. The cleaner is optional for anyone who builds the consumer directly, so existing constructors keep working.

**Delete with a query instead of loading the entity.** Removing zero rows is not an error, which makes cleanup idempotent.

**Set `snapshot.mode` to `no_data`.** The relay then never snapshots existing rows. This replaced `snapshot.include.collection.list`, which has no effect without a snapshot.

**Store offsets with Debezium's JDBC offset store.** They go in `outbox_schema.debezium_offset_storage` in the source database, which avoids having to mount a durable file. Debezium creates the table.

**No audit trail.** A `processed_at` column with scheduled cleanup was considered and rejected, because nobody needs the processed rows.

## Risks / Trade-offs

- [If the stored position is lost, rows not yet relayed stay in the table and are never published, because there is no snapshot] → Accepted in exchange for never replaying history. Leftover rows indicate unpublished events.
- [Publishing succeeds but the process stops before the delete] → The event may be delivered twice, so consumers must tolerate duplicates.

## Known defects found during backfill

All were reproduced on 2027-01-01 against real containers, using the code at commit `9af58bf`. They are addressed by the change `fix-cdc-relay-and-outbox-defects`.

- **The CDC runtime does not start.** It requires an `OutboxCleaner` bean but scans only its own package, so the adapter in the outbox module is never found. This hides the two defects below in the released runtime.
- **The delete fails outside a transaction.** `OutboxCleanerJpa` runs a modifying query, but neither it nor its caller opens a transaction. Called without one, as on the relay's engine thread, it throws `InvalidDataAccessApiUsageException: No active transaction for update or delete query`. This contradicts "Relayed rows are deleted". The consumer lets the error through after the message has already been published.
- **The relay does not start again once the offset table exists.** The table name is configured with its schema, `outbox_schema.debezium_offset_storage`. Debezium 3.5.1 looks for a table with that literal name, does not find it, and tries to create it again. The engine then repeats `relation "debezium_offset_storage" already exists` and never begins polling. This contradicts "Relay position survives restarts".

The existing tests did not reveal any of them:

- The CDC runtime module has no tests.
- `OutboxCleanerJpaTest` uses a mock.
- `OutboxJpaIT` runs inside a test transaction, and the build does not execute it because its name ends in `IT`. When run explicitly, its delete test fails for another reason, described in the Spring Boot 4 change.
- `DebeziumMessageRelayTest` uses file-based offsets.
