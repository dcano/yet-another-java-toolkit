# Proposal

> Backfilled from `_specs/change-log-in-readme.md` and `_plans/change-log-in-readme.md`.
> Merged through PR #6 (commit `cc7844c`), after v2.1.0.

## Why

People using the toolkit had to read git history or GitHub releases to find out what changed between versions, and whether an upgrade needed work on their side.

## What Changes

- Add a `## Changelog` section to `README.md` covering every released version, newest first.
- Group entries under `Added`, `Changed`, `Fixed`, and `Breaking Changes`.

## Capabilities

### New Capabilities

- `changelog`: the record of notable changes per released version that the project offers its users.

### Modified Capabilities

None.

## Impact

- `README.md` only. No code, build, or API changes.
