# Proposal

## Why

A new service cannot get the toolkit working by following the README. Adding the auto-configuration dependency activates nothing, the quick start publishes no events, and the relay is described as runnable but cannot be run with `java -jar`. The product that wrote `_docs/toolkit-change-proposals.md` ran into these and other small defects (item 10).

## What Changes

- Activate the toolkit when `toolkit-autoconfiguration` is on the classpath. Today each application has to import the configuration class itself.
- Make Micrometer a regular dependency. It is declared optional, but the configuration fails to load without it.
- **BREAKING** Stop passing Lombok on to services.
- Build runnable archives of the relay and the performance test application.
- Keep outbox partition numbers between 0 and the configured number of partitions, and accept events without a partition key.
- Publish the toolkit under the MIT license. The repository is public but has no license, so nobody has permission to use it.
- Correct the README: quick start, method names, versions, repository addresses, and the mention of a BOM that does not exist.

## Capabilities

### New Capabilities

- `toolkit-setup`: what a service gets by adding the toolkit, what it has to provide, and under which license.
- `outbox-storage`: how a service's events are stored in the outbox table.

### Modified Capabilities

None.

## Impact

- `toolkit-autoconfiguration`, `toolkit-outbox-jpa-postgres`, the POMs of the modules that use Micrometer or Lombok, both runnable modules, `README.md`, and a new `LICENSE` file.
- Services that use Lombok without declaring it must add it. Services that import `ToolkitAutoconfiguration` can keep the import.
- Best released together with `upgrade-spring-boot-4-2-and-dependencies` as 3.0.0, so that services deal with one major version.
