# Design

## Context

Reproduced on 2027-01-01 at commit `9af58bf` against PostgreSQL:

| Problem | Observed |
|---|---|
| Version conflicts accepted | Two writes of version 5 of one aggregate gave two rows |
| Transactions ignored | The event was still there after its transaction was rolled back |
| No recovery | After the server dropped the connection, every read failed, while a pooled connection worked again |
| Tenants mixed | Reading one aggregate ID returned the events of two tenants |
| Incomplete events | Aggregate ID `unknown`, version 0, and the payload class name as aggregate type |
| Wrong numbering | Two events on a new aggregate were both version 0 |
| Lost identity, not in the report | New event ID and date, and no tenant, for event classes with a constructor without arguments |

The numbering problem is an operator precedence error: `isNull(version) ? 0 : version + events.size()` leaves out the event count when the version is null.

The only known user of the event store, `state-propagation-debezium`, rebuilds aggregates with the number of events as version. That matches the intended numbering, so its aggregates continue correctly.

The solution has not been tried yet, unlike those of the other changes that come from this report.

## Goals / Non-Goals

**Goals:**

- Conflicts and failures are visible to the caller.
- A service with no duplicates upgrades by changing its read calls only.

**Non-Goals:**

- Snapshots, projections, or reading across aggregates.
- Repairing existing data automatically.

## Decisions

**Correct the numbering before adding the index.** The index would otherwise reject every new aggregate that starts with two events.

**Use a unique index on the tenant with null replaced by an empty string.** PostgreSQL treats nulls as different values, so a plain index would not protect services without tenants. `NULLS NOT DISTINCT` says this more clearly but needs PostgreSQL 15, and the toolkit supports 14. The new index replaces the existing one on aggregate type, ID, and version if the query plan for reads stays as good.

**Let the migration fail when there are duplicates.** Every aggregate that started with two or more events has them. The order of those events has to be worked out from the date in the payload, which someone should check, so it is not done silently at startup. The README will give one query that finds duplicates and one that proposes new versions. Since later events were numbered from the event count, the missing versions are exactly the ones those first events need.

**Get the connection from Spring for each call.** `DataSourceUtils` returns the connection of the current transaction, or one from the pool when there is none. Without a transaction, an append opens a short local one, so that a batch stays all or nothing. With nothing left to close, the class stops being `Closeable`. The alternative, `JdbcTemplate`, would work too, but adds a second way to handle errors for two statements.

**Add a concurrency error as a subtype of `EventStoreException`.** Existing error handling keeps working, and callers can answer a conflict differently. It is raised only when the new index rejects the event, not for a repeated event ID.

**Replace the read method instead of adding one.** The new version takes tenant, aggregate type, and aggregate ID. Keeping the old method would leave a way to mix tenants, and removing it makes the compiler find every call. Services without tenants pass null.

**Restore metadata from the columns.** Aggregate type, ID, and version are already stored but not selected. Event ID, date, and tenant come from the payload, which `harden-command-handling` makes readable.

## Risks / Trade-offs

- [A service with duplicates does not start after the upgrade, because the migration fails] → Run the query that finds duplicates before upgrading, and say so at the top of the release notes.
- [Repairing versions can put events in the wrong order if their dates are equal] → The repair query marks those cases for manual review.
- [Services may rely on events surviving a rollback, for example for auditing] → Call it out as a breaking change. They can append in a separate transaction.
- [Building the index locks the table for writes] → Run the upgrade in a maintenance window if the table is large.

## Migration Plan

1. Find duplicates, repair them, and check again. The corrected numbering is not active yet, so stop writers until the upgrade is complete.
2. Upgrade to 4.0.0 and add the tenant to every read.
3. To roll back, return to the previous version and drop the unique index. Without that step, new aggregates with two or more events would be rejected.
