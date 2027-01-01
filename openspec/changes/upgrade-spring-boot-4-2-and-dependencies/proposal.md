# Proposal

## Why

Open-source support for Spring Boot 4.0, which the toolkit uses, ended on December 31, 2026. The current release is 4.2.1. Several other dependencies have fallen further behind. CloudEvents is two major versions back, and the project pins versions of libraries that Spring Boot already manages, holding them below what the framework is tested with.

Spring Boot 4.2 also changed what `spring-boot-starter-amqp` means, so services cannot move to 4.2 and keep using the toolkit's RabbitMQ modules until the toolkit moves too.

## What Changes

- **BREAKING** Build against Spring Boot 4.2.1. Consuming services must be on Spring Boot 4.2.x.
- **BREAKING** Move the CloudEvents SDK from 3.0.0 to 5.1.0. Its `CloudEvent` type is part of the toolkit's publisher API.
- Switch the RabbitMQ modules from `spring-boot-starter-amqp` to `spring-boot-starter-rabbitmq`. The protocol and the `spring.rabbitmq.*` settings stay the same.
- Move Debezium from 3.5.1.Final to 3.8.0.Final.
- Stop pinning versions that Spring Boot manages: the PostgreSQL driver, Commons Codec, Flyway, and Jakarta Inject.
- Raise Lombok and the Maven compiler and Failsafe plugins.
- Replace `RestTemplate`, now marked for removal, in the performance test application.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `platform-baseline`: the supported platform moves from Spring Boot 4.0.x to 4.2.x.

## Impact

- All module builds through the root `pom.xml`. Starter changes in `toolkit-message-publisher-rabbitmq`, `toolkit-state-propagation-debezium-runtime`, and `toolkit-state-propagation-performance-test`. One added dependency in `toolkit-cdc-debezium-postgres`.
- In trials, no production source change was needed apart from the optional `RestTemplate` replacement.
- Consuming services must upgrade Spring Boot together with the toolkit, and switch starter if they declare `spring-boot-starter-amqp` themselves.
- Depends on `fix-cdc-relay-and-outbox-defects`, whose end-to-end test is needed to verify this upgrade. Best started after `harden-command-handling`, so that services on Spring Boot 4.0 also get those fixes.
- Covers item 6 of `_docs/toolkit-change-proposals.md`, which asks for 4.1.4 now and 4.2 later; design.md explains why this goes directly to 4.2.1.
