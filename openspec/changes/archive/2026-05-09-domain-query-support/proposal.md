# Proposal

> Backfilled from `_specs/domain-query-support.md`. No plan file was ever written for this feature, so design.md and tasks.md are reconstructed from the answered open questions in that spec and from the shipped code.
> Shipped in v0.0.3 through PR #2 (commit `b6dc1bd`).

## Why

The toolkit gave commands a typed bus, handlers, and instrumentation, but left each service to invent its own way of modeling reads. Queries should feel as familiar to write as commands, without the transaction and event machinery they do not need.

## What Changes

- Add a typed query model: a query contract, a base query with a generated identifier and timestamp, and a handler contract.
- Add a query bus with an in-process implementation that routes each query to its single handler and returns results as a reactive stream.
- Reject duplicate handlers at startup and report missing handlers on dispatch.
- Record query duration in a Micrometer timer, `twba.query.execution`, behind the existing instrumentation property.
- Auto-configure the in-process query bus when the service does not define its own.

## Capabilities

### New Capabilities

- `query-bus`: dispatch of read-only domain queries to their handlers, and observation of their execution time.

### Modified Capabilities

None.

## Impact

- `toolkit-core`: new `io.twba.tk.query` package.
- `toolkit-autoconfiguration`: new query bus bean.
- The public API exposes Reactor's `Flux`, so Reactor is part of the query contract.
- Additive; no breaking change.
