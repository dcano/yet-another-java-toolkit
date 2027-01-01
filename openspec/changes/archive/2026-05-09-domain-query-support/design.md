# Design

## Context

The command side already had a contract, a base class, a handler, an in-process bus, and a chain of decorators. The query side follows that structure wherever reads allow it. See proposal.md for the motivation.

## Goals / Non-Goals

**Goals:**

- Symmetry with the command model.
- A bus contract that can support asynchronous handlers later without a breaking change.

**Non-Goals:**

- Transactions, event appending, or outbox writes on the query path.
- Enforcing a tenant on every query.

## Decisions

**Interface plus base class.** `DomainQuery<R>` is an interface, and `DefaultDomainQuery<R>` fills in the identifier, timestamp, and name. An abstract class alone would have forced inheritance on consumers.

**Return `Flux<R>` from handlers and from the bus.** The original requirement described a plain `R`. The open question on reactive dispatch was answered in favor of `Flux`, so that asynchronous handlers would not need a contract change later. Single-result queries return a one-element stream.

**Key handlers by class name and check for duplicates in the constructor.** The bus is built at startup, so a duplicate stops the application context instead of surfacing on the first dispatch.

**Use a decorator for instrumentation.** It reuses the approach and the property from the command bus. Timing starts at subscription and ends when the stream terminates, because creating the `Flux` does no work.

**Leave tenancy to the query.** A query opts in by implementing `TenantAware`. The bus neither checks nor requires it.

## Risks / Trade-offs

- [A handler that throws before returning its stream surfaces differently depending on instrumentation: as an error signal when enabled, as a direct throw when disabled] → The exception itself is the same in both cases.
- [The query type is read from the handler's first generic interface, so handlers built through lambdas or deeper class hierarchies may not resolve] → Same constraint as command handlers.
