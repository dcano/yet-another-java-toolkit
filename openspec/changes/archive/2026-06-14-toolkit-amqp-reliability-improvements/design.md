# Design

## Context

The relay already published in CloudEvents AMQP binary mode, which keeps attributes in headers and only the payload in the body. The gaps were around it: publishing was fire-and-forget, the exchange was declared only under the `dev` profile, and consumers had no support at all. See proposal.md for the motivation.

## Goals / Non-Goals

**Goals:**

- Turn silent failures into visible ones where the toolkit can detect them.
- Make every consumer-side feature opt-in, so upgrading changes nothing by itself.

**Non-Goals:**

- Correlated publisher confirms.
- Creating consumer queues automatically.

## Decisions

**Mandatory flag with a returns callback, off by default.** This reports messages that reach the broker but match no queue. Correlated confirms were considered as a stronger guarantee but change the threading model and throughput. The returns callback only fires if the connection factory also has returns enabled, so the relay sets both from the same property.

**Declare the exchange in the relay, in all environments.** It is explicitly durable and not auto-deleted, to match what consumers declare. A mismatch would cause a channel error.

**A message converter rather than a custom listener annotation.** A `@CloudEventListener` annotation would have been more explicit, but the converter works with ordinary `@RabbitListener` methods and needs fewer changes in consumers.

**Resolve event classes through a registry.** The plan was to load the class named in the header directly. That cannot work, because the publisher lowercases the type and the original class name cannot be recovered from it. Consumers annotate their event classes with `@EventDefinition` instead, and a registry maps types to classes. It also stops a message header from choosing which class is loaded, and lets consumers use their own class for an event.

**A builder for dead-lettering rather than auto-configuration.** Auto-configuration could declare unexpected queues in services that manage their own topology. The builder also sets the dead-letter routing key, which the plan did not mention, so that a message published with any key still reaches the dead-letter queue.

## Risks / Trade-offs

- [Binding to the wrong exchange or key fails silently] → RabbitMQ gives no signal, so the README warns about it prominently.
- [The relay declares the exchange from `cdc.service-name` but publishes to the one named after the application recorded in the event] → The two values must be configured to match.
- [A row counts as published even when its message is returned as unroutable, because returns arrive asynchronously] → Returns make the loss visible but do not prevent it.
- [Dead-lettering applies only to messages rejected without requeue] → Listener containers that requeue rejected messages by default still need to be configured accordingly.

## Differences from the original plan

- The event registry and `@EventDefinition` replaced direct class loading, as explained above.
- The documentation went into `README.md`. The plan named `_skills/toolkit-guide.md`, which is not in this repository.
- The original testing guideline said a message without a type should raise no exception. The plan chose to raise a conversion error instead, and that is what shipped.
