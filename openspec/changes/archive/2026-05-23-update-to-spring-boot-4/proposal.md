# Proposal

> Backfilled from `_specs/update-to-spring-boot-4.md` and `_plans/update-to-spring-boot-4.md`.
> Shipped in v1.0.0 through PR #3 (commit `48b390c`).

## Why

The toolkit was on the last Spring Boot 3.5 line and had to move to Spring Boot 4 to stay on a supported platform. Boot 4 brings Jackson 3, which changes types in the toolkit's public API, so the move had to be a deliberate major release.

## What Changes

- **BREAKING** Move all modules from Spring Boot 3.5.10 to 4.0.6, with no compatibility layer for Boot 3.
- **BREAKING** Replace Jackson 2 (`com.fasterxml.jackson`) with Jackson 3 (`tools.jackson`) in all code, including public constructors that accept a JSON mapper.
- Move Debezium from 3.4.1.Final to 3.5.1.Final.
- Adopt Boot 4's renamed and modular starters, and its new package for entity scanning.
- Remove unused dependencies and version overrides that the Spring Boot BOM already manages.
- Correct the release workflow so the chosen release type sets the version being released.

## Capabilities

### New Capabilities

- `platform-baseline`: the framework and JSON library generations the toolkit supports and exposes to consuming services.

### Modified Capabilities

None. Command and query bus behavior is unchanged.

## Impact

- Consuming services must be on Spring Boot 4 and Jackson 3 before upgrading to 1.0.0.
- Affected modules: `toolkit-core`, `toolkit-event-store-jdbc-postgres`, `toolkit-outbox-jpa-postgres`, `toolkit-cdc-debezium-postgres`, `toolkit-autoconfiguration`, and both runnable modules.
- Testcontainers moved to its 2.x artifact names, with versions managed by the Spring Boot BOM.
