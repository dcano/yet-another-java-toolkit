# Proposal

> Backfilled from `_specs/command-handler-execution-time.md` and `_plans/command-handler-execution-time.md`.
> Shipped in v0.0.2 through PR #1 (commit `c4a62c4`).

## Why

Services built on the toolkit had no view of how long their commands take. Measuring inside the command bus gives every service that signal without touching its handlers or aggregates.

## What Changes

- Add a decorator at the outermost position of the in-process command bus pipeline that measures the wall-clock time of each command.
- Record the duration in a Micrometer timer, `twba.command.execution`, tagged with the command name, and log it at DEBUG.
- Add the property `io.twba.tk.properties.instrumentation.enabled` (default `false`), which controls both outputs.
- Auto-configure the in-process command bus when the service does not define its own.

## Capabilities

### New Capabilities

- `command-bus`: how commands are dispatched to handlers and how their execution is observed. This change covers execution timing and default wiring only; the dispatch behavior that predates it is not specified here.

### Modified Capabilities

None.

## Impact

- `toolkit-core`: new decorator, new `instrumentation` property group, new constructor on the in-process command bus, optional Micrometer dependency.
- `toolkit-autoconfiguration`: new command bus bean.
- No breaking change. The existing constructors keep their behavior with instrumentation off.
