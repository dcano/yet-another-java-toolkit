# Design

## Context

Before this change the in-process bus wrapped each handler in two decorators: a transactional one around one that publishes buffered events to the outbox. See proposal.md for the motivation.

## Goals / Non-Goals

**Goals:**

- Measure every command without changes to handlers.
- Add no mandatory runtime dependency to `toolkit-core`.

**Non-Goals:**

- Warning thresholds per command type.
- Structured log fields beyond command name and duration.
- Histogram percentile configuration.

## Decisions

**Place the decorator outside the transaction.** The measurement then reflects the cost a caller actually sees, including commit. Placing it inside would have measured handler logic only.

```
InstrumentationCommandHandlerDecorator          <-- new, outermost
  +-- TransactionalCommandHandlerDecorator
        +-- PublishBufferedEventsCommandHandlerDecorator
              +-- <user handler>
```

**Keep the decorator in the chain at all times and gate it with a flag.** When disabled it delegates straight away with no timing overhead. The alternative, adding it only when enabled, would have made the pipeline shape depend on configuration.

**Emit a Micrometer timer plus a DEBUG log.** Metrics are the primary output and the log helps local diagnosis. Micrometer is an optional dependency and the registry may be absent.

**Keep the existing constructors.** They delegate to the new one with default properties and no registry, so existing callers see no change.

## Risks / Trade-offs

- [The `command` tag uses the simple class name, so two commands with the same simple name in different packages share a timer] → Accepted; fully qualified names would make the metric hard to read.
- [Micrometer may be missing at runtime] → The registry is injected as optional and checked before use.

## Differences from the original plan

- The plan made the auto-configured bus conditional on a transaction manager only. The shipped bean also requires a domain event appender.
