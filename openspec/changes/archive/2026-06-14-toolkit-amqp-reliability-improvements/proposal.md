# Proposal

> Backfilled from `_specs/toolkit-amqp-reliability-improvements.md`, `_plans/toolkit-amqp-reliability-improvements.md`, and the analysis in `_docs/toolkit-improvemets-round-1.md`.
> Shipped in v2.0.0 through PR #4 (commit `217a75c`).

## Why

Building a real outbox to CDC to RabbitMQ to projector pipeline exposed gaps that lose messages silently. Unroutable messages vanished, the relay depended on a consumer having created the exchange first, and consumers had to know raw header names and set up their own dead-lettering.

## What Changes

- Optionally report unroutable messages instead of dropping them silently, controlled by `cdc.publisher-returns` (default `false`).
- Have the CDC relay declare its own topic exchange in every environment, not only under the `dev` profile.
- Add an opt-in message converter that turns CloudEvents messages into typed domain events, backed by a registry of annotated event classes.
- Add a builder that declares a durable queue together with its dead-letter exchange and queue.
- Document the exchange and routing key naming convention, and the silent failure caused by getting it wrong.

## Capabilities

### New Capabilities

- `amqp-publishing`: how the relay addresses, formats, and publishes domain events to RabbitMQ, and how delivery problems are reported.
- `amqp-consumption`: what the toolkit gives consuming services to receive typed domain events and dead-letter the ones they reject.

### Modified Capabilities

None.

## Impact

- `toolkit-message-publisher-rabbitmq`: publisher returns, converter, event registry, queue builder, and the module's first tests.
- `toolkit-core`: `@EventDefinition` annotation and the `publisherReturns` relay property.
- `toolkit-state-propagation-debezium-runtime`: exchange declaration and returns wiring.
- `README.md`: new section on consuming events.
- Existing listeners and publishers keep working unchanged.
