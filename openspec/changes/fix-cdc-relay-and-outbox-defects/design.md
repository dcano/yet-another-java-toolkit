# Design

## Context

Each defect was reproduced on 2027-01-01 against real PostgreSQL and RabbitMQ containers, using the code at commit `9af58bf`:

| # | Symptom | Cause |
|---|---|---|
| 1 | Runtime fails with "required a bean of type `OutboxCleaner` that could not be found" | The application scans only `io.twba.tk.cdc.message_relay`; the cleaner lives in `io.twba.tk.cdc.outbox` |
| 2 | "No active transaction for update or delete query" | `OutboxCleanerJpa` runs a modifying query and nothing on the relay's thread opens a transaction |
| 3 | Endless "relation `debezium_offset_storage` already exists" on the second start | Debezium looks for a table literally named `outbox_schema.debezium_offset_storage`, misses it, and tries to create it |
| 4 | "Could not find a FormatMapper for the JSON format" when an outbox row is flushed | The JSON columns need a Hibernate JSON mapper, and Hibernate 7.2 only supports Jackson 2 |
| 5 | Events that RabbitMQ refuses are deleted from the outbox | `publish()` returns as soon as the message is sent, and the refusal arrives later |
| 6 | `/actuator/health` says `UP` after the Debezium engine has stopped | Nothing observes the engine |
| 7 | None of this failed the build | Surefire skips classes ending in `IT`, and Failsafe is not configured |

Defect 1 hides all the others in the released runtime. Defect 2 also hides 5: as long as the delete fails, no row can be lost.

The decisions below were tried together in a throwaway copy of the repository. With them, the build passed with the integration tests included. The runtime published four events, deleted their rows, and resumed after a restart without publishing anything twice.

The relay was then tested against a broker that refuses messages, once with fixes 1 to 4 only and once with all of them:

| Situation | Fixes 1 to 4 | All fixes |
|---|---|---|
| Exchange does not exist | Row deleted, **event lost**, health `UP` | Row kept, health `DOWN`, delivered after a restart |
| Queue is full and rejects messages | Row deleted, **event lost**, health `UP` | Row kept, health `DOWN`, delivered after a restart |
| Broker down, then back | Engine stopped, health back to `UP`, new events pile up | Engine stopped, health stays `DOWN`, all delivered after a restart |

## Goals / Non-Goals

**Goals:**

- Meet the existing `outbox-relay` requirements on the current platform, Spring Boot 4.0.6.
- Make the build fail if any of these defects returns.

**Non-Goals:**

- Upgrading dependencies.
- Auto-discovery of `ToolkitAutoconfiguration`; see `fix-setup-packaging-and-readme`.
- Restarting the engine without restarting the process, or retrying a failed message.
- Keeping events that no queue is bound to receive. RabbitMQ confirms those, and `amqp-publishing` already defines how to report them.

## Decisions

**Declare the cleaner explicitly in the runtime.** The runtime defines an `OutboxCleaner` bean and limits entity and repository scanning to the outbox persistence package. Importing the outbox module's existing configuration was rejected: it also creates the outbox writer, which needs partition settings that a relay does not have.

**Open the transaction in the JPA cleaner.** `OutboxCleanerJpa.deleteByUuid` becomes transactional. Putting the transaction in the CDC module would tie it to Spring, and it would have to be repeated by anyone who builds their own relay.

**Wait for the publisher confirm before deleting.** The publisher sends with correlated confirms and waits a limited time, 5 seconds by default. A refusal or a timeout is an error, so the row is not deleted. The runtime turns confirms on in its own configuration, next to publisher returns, so that a property cannot switch them off by accident. Other users of the publisher class without confirms keep today's behavior. Collecting confirms in batches would be faster, but the relay already handles one event at a time and deletes each row separately.

**Stop at an event that cannot be delivered.** This is what the relay already does when the broker is down. Skipping the event would lose it or change the order, and a retry loop would hide the problem. After a restart, the relay resumes from its stored position, which is before the failed event.

**Report health from the engine's completion callback.** The relay records that the engine has ended, and a health indicator in the runtime turns that into `DOWN`. The engine reports errors there, while the connector callback in use today does not say why it stopped. The indicator is part of overall health, not of the liveness group, so that operators decide whether `DOWN` restarts the process.

**Give Debezium an unqualified offset table name and set the schema on the connection.** The offset store connects with `currentSchema=outbox_schema` and uses `debezium_offset_storage`. An existing table stays where it is and is found. The alternative, overriding the create statement with `IF NOT EXISTS`, would mean copying Debezium's table definition and keeping it in step. The property names move from the deprecated forms to the current ones at the same time.

**Map the JSON columns as text with an explicit cast.** The entity already holds JSON as strings, so Hibernate does not need to know about JSON. Casting on write removes the need for a mapper on every Hibernate version, with no schema change. Alternatives: adding Jackson 2 as a dependency, which goes against the platform baseline, or registering a custom mapper, which would affect the whole persistence unit of the consuming service.

**Run integration tests with Failsafe.** It picks up the existing `*IT` names. Renaming the classes so that Surefire runs them would work but loses the separation.

**Run `OutboxJpaIT` outside a test transaction.** The surrounding transaction is what hid defect 2. Its fixture also needs valid JSON in the metadata field, which is currently an empty string.

### Order relative to the platform upgrade

Do this change first:

- The runtime is unusable today. This can ship as a patch without asking any service to change platform.
- The upgrade breaks the relay in a way the current tests miss. With Debezium 3.8, the existing tests all pass while the relay's engine dies on startup. The end-to-end test added here catches that.
- The upgrade only fixes defect 4. Defect 3 was confirmed to remain with Debezium 3.8, and the code behind defects 1 and 2 does not depend on versions.
- Nothing here has to be undone by the upgrade. The same fixes were tested on Spring Boot 4.2.1.

## Risks / Trade-offs

- [The relay does not publish rows already in the outbox when it starts without a stored position, so events written between stopping a v2.0.0 relay and starting this one may be missed] → Let the old relay drain the outbox while writers are paused, then switch.
- [The CDC database user needs to delete from the outbox table and to create and write the offset table] → Document the required privileges, and run the integration test with exactly those. The publication has to be created beforehand, because Debezium would otherwise create one for all tables, which needs a superuser.
- [One event that is always refused blocks all later ones] → Intended: nothing is lost, and health shows it. Document how to find the event in the log and remove the cause. Deleting its row does not help, because the relay reads the replication log and not the table.
- [An event can be published twice if the confirm arrives late] → Consumers must already expect this. They can use the message ID to detect it.
- [Waiting for each confirm lowers throughput] → Not measured. Run the performance test application before and after.
- [The relay publishes to an exchange named after the event's source, but declares the one named after `CDC_SERVICE_NAME`. If they differ, every event is refused] → Until now this lost events silently; now the relay stops. Document that both names must be equal.
- [CI takes longer, and an unreliable container test could block a release] → The five existing RabbitMQ tests and three outbox tests add roughly a minute; use explicit waits instead of sleeps in the new test.

## Migration Plan

1. Release as 2.1.1. Consuming services only raise the version. Nobody runs the v2.1.0 relay in production, so no events are waiting to be recovered from it.
2. For the CDC runtime, check the database privileges, check that `CDC_SERVICE_NAME` equals the application name of the producing service, and monitor `/actuator/health`. Drain the outbox with the old version, then deploy.
3. To roll back, return to v2.0.0, which keeps its position in memory and does not delete rows. v2.1.0 is not a usable target.
