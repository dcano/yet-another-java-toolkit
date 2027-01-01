# Proposal

## Why

The CDC runtime released in v2.1.0 does not start, so events written to the outbox never reach RabbitMQ. Behind that failure are two more defects that break the cleanup and restart behavior v2.1.0 was meant to deliver, plus one that stops some services from writing to the outbox at all. None of them was noticed because the build never runs the integration tests.

Fixing only those would make things worse. Once rows are really deleted, an event that RabbitMQ refuses is lost for good, and nobody is told when the relay stops. `_docs/toolkit-change-proposals.md` (items 7 and 8) raises both points, and both were confirmed.

## What Changes

- Make the CDC runtime start: it currently fails because no outbox cleaner is available to it.
- Make relayed rows actually get deleted: the delete currently runs without a transaction and fails.
- Delete a row only after RabbitMQ has confirmed the message. Today the relay does not wait for an answer.
- Report the relay as `DOWN` when it has stopped relaying. Today it stays `UP`.
- Make the relay start again when its offset table already exists: it currently tries to create the table forever.
- Let services write to the outbox when Jackson 3 is their only JSON library.
- Run the integration tests as part of `./mvnw clean verify`, and add one that runs the CDC runtime from outbox row to RabbitMQ message, including a restart.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `outbox-relay`: adds requirements for starting from the documented configuration, for publishing undelivered events after a restart, and for health. Makes explicit that a row is kept until the broker confirms its message. The deletion and restart requirements already describe the intended behavior and do not change.
- `platform-baseline`: adds the requirement that the toolkit works in services that have no Jackson 2.

## Impact

- `toolkit-outbox-jpa-postgres`: outbox cleaner, mapping of the two JSON columns, test fixture, and integration test.
- `toolkit-message-publisher-rabbitmq` and `toolkit-cdc-debezium-postgres`: waiting for the confirm, and keeping track of whether the engine is running.
- `toolkit-state-propagation-debezium-runtime`: bean wiring, offset storage settings, publisher confirms, health indicator, and its first integration test.
- Operators: the relay now stops at an event it cannot deliver, where it used to go on without it. Monitoring has to watch `/actuator/health`.
- Root `pom.xml`: Failsafe plugin. The publish and release workflows pick it up without changes because both already run `clean verify`, which will take longer.
- No public API, database schema, or property name visible to consuming services changes, so this can ship as patch release 2.1.1.
- Should be implemented before `upgrade-spring-boot-4-2-and-dependencies`; the reasons are in design.md.
