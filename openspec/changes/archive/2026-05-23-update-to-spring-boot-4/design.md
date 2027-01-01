# Design

## Context

The project was already on the newest 3.5.x release, so the recommended preparation step was done and the version could be raised directly. Several things known to break in Boot 4 migrations were checked and found not to apply: `@MockBean`, `@SpyBean`, and Undertow are not used, and `javax.sql.DataSource` is part of Java SE.

## Goals / Non-Goals

**Goals:**

- One clean cut-over across all modules.
- Let the Spring Boot BOM own every version it manages, unless there is a reason to override it.

**Non-Goals:**

- Supporting Boot 3 and Boot 4 from the same release.
- New features or new tests. Existing tests are the safety net.

## Decisions

**Clean cut-over, no shim.** Supporting both generations would have meant two sets of JSON types in the public API.

**Use `JsonMapper` rather than `ObjectMapper` in component signatures.** Boot 4 auto-configures a `JsonMapper` bean, so injection works without extra wiring. Jackson 3 mappers are immutable and built through a builder, which replaced `new ObjectMapper()` in production and test code.

**Drop the explicit JSR-310 module.** Jackson 3 includes Java time support, so the separate dependency in the event store module was removed instead of being moved to new coordinates.

**Remove overrides and unused entries.** This covers the explicit `spring-boot-starter-security`, `jakarta.validation-api`, `jakarta.transaction-api`, `jakarta.el`, and Testcontainers BOM versions, the unused `hypersistence-utils-hibernate-62` library, and the unused springdoc property.

**Use the properties migrator only during the migration.** `spring-boot-properties-migrator` was meant as a temporary aid and is absent from the released POMs.

## Risks / Trade-offs

- [Consumers must upgrade Spring Boot, Jackson, and the toolkit together] → Released as a major version and flagged as breaking.
- [Transitive libraries may still bring Jackson 2 onto the classpath] → Accepted; toolkit code no longer refers to it. See the known defect below for a case that depends on it.

## Migration Plan

Consuming services upgrade to Spring Boot 4, move their own JSON code to Jackson 3, and then raise the toolkit version. To roll back, stay on or return to 0.0.3.

## Differences from the original plan

- The plan suggested registering `ToolkitAutoconfiguration` for auto-discovery, as an optional step to confirm first. It was not done: the class is still a plain `@Configuration` with no imports file, so services have to import it themselves.
- The release workflow correction was not in the plan.

## Known defects found during backfill

- **Outbox writes need a JSON library that Hibernate can detect.** The outbox entity maps two JSON columns. With Hibernate 7.2.12 (managed by Boot 4.0.6) and only Jackson 3 on the classpath, flushing an outbox row fails with "Could not find a FormatMapper for the JSON format". Reproduced on 2027-01-01 on the test classpath of `toolkit-outbox-jpa-postgres`. Services that also have Jackson 2 on the classpath, as the CDC runtime does through Debezium, are not expected to hit it.
- **The build did not catch this** because `OutboxJpaIT` is not run by `./mvnw clean verify`: Surefire skips classes ending in `IT` by default and no Failsafe plugin is configured.
