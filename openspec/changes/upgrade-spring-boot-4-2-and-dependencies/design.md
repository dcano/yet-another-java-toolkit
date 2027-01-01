# Design

## Context

Versions were checked on Maven Central on 2027-01-01:

| Dependency | Now | Target | Latest | Managed by Spring Boot 4.2.1 |
|---|---|---|---|---|
| Spring Boot | 4.0.6 | 4.2.1 | 4.2.1 | n/a |
| Debezium | 3.5.1.Final | 3.8.0.Final | 3.8.0.Final | no |
| CloudEvents SDK | 3.0.0 | 5.1.0 | 5.1.0 | no |
| PostgreSQL driver | 42.7.9 | 42.7.15 | 42.7.15 | yes |
| Commons Codec | 1.16.0 | 1.22.1 | 1.23.0 | yes |
| Flyway (tests only) | 11.20.3 | 12.11.0 | 13.15.0 | yes |
| Jakarta Inject | 2.0.1 | 2.0.1 | 2.0.1 | yes |
| Lombok | 1.18.46 | 1.18.48 | 1.18.48 | yes, but the compiler plugin needs it stated |
| Maven compiler plugin | 3.14.1 | 3.16.0 | 3.16.0 | only through the Boot parent, which is not used |
| Maven Failsafe plugin | 3.5.5 | 3.6.1 | 3.7.0 | only through the Boot parent, which is not used |

Spring Boot also brings Spring Framework 7.1, Spring AMQP 4.2, Hibernate 7.4, Jackson 3.1.9, Kafka client 4.4, and JUnit 6.1.

This version set was tried in a throwaway copy of the repository, together with the fixes from `fix-cdc-relay-and-outbox-defects`:

- The full build passed, integration tests included.
- A relay on the target versions took over the database of a relay on the current versions. It resumed from the stored position, published the rows written in between, and repeated nothing.

## Goals / Non-Goals

**Goals:**

- One supported platform version, with Spring Boot deciding every version it manages.
- No change in the messages on the wire, the database schema, or the configuration of the CDC runtime.

**Non-Goals:**

- Adopting AMQP 1.0.
- Supporting Spring Boot 4.0 and 4.2 from the same release.
- Upgrading GitHub Actions, the Maven wrapper, or Java.

## Decisions

**Go straight to 4.2.1 instead of stopping at 4.1.** The product that reported the problems suggested 4.1.4 first, because it had not got the relay to work on 4.2.1. This version set does, and it also has five more months of support:

| Spring Boot | Open-source support ends | Toolkit |
|---|---|---|
| 4.0 | December 31, 2026 | Current |
| 4.1 | July 31, 2027 | Works on 4.1.4 with Kafka pinned to 4.1.2, except that the relay was not fully tested, according to the report |
| 4.2 | December 31, 2027 | Works with Debezium 3.8.0 and no pinned Kafka version, relay included |

The build needed only the starter change, and nothing else in the 4.1 upgrade notes affects this project. An intermediate release would ask consumers to move twice. The fixes from `harden-command-handling` were also tried on this version set and gave the same results as on 4.0.6.

**Upgrade Spring Boot and Debezium in the same change.** Spring Boot decides the Kafka version, and Debezium 3.5.1 does not start with the one in 4.1.4 or 4.2.1: it stops with `Missing required configuration "bootstrap.servers"`, according to the report. Debezium 3.8.0 starts with the version in 4.2.1. Pinning an older Kafka version would also work, at least on 4.1.4, but would have to be undone later.

**Use `spring-boot-starter-rabbitmq`.** In 4.2, `spring-boot-starter-amqp` provides generic AMQP 1.0 support and no longer brings in the RabbitMQ classes, so the publisher module stops compiling. The renamed starter keeps AMQP 0.9.1 and all `spring.rabbitmq.*` properties. See the [Spring Boot 4.2 release notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes), "AMQP 0.9 Support Moved". The AMQP 1.0 starters would change the protocol and the listener API for no benefit here.

**Add `debezium-storage-common` explicitly.** The JDBC offset store needs it in 3.8, but declares it as `provided`, so it is not pulled in. Without it the application starts, but the engine stops with `NoClassDefFoundError: io/debezium/spi/storage/DefaultOffsetStorageReader`. The module-level tests do not notice, because they use the file-based store. The CDC runtime integration test does.

**Follow Spring Boot for managed versions, even where a newer one exists.** Flyway and Commons Codec have newer releases than Boot manages. Boot's own Flyway integration is built and tested with 12.x, and consuming services get Boot's versions anyway. The newest versions also passed the build, so this is a maintenance choice and not a technical limit.

**Release as a new major version.** Consumers must move to Spring Boot 4.2 and may have to deal with two major versions of CloudEvents. The jump to Spring Boot 4 was released as 1.0.0 for the same kind of reason. A minor release would be easy to pick up by accident in a service still on 4.0, where the new RabbitMQ starter is not managed.

## Risks / Trade-offs

- [Services that declare `spring-boot-starter-amqp` themselves silently switch to AMQP 1.0 support] → Call it out under Breaking Changes, with the replacement starter.
- [CloudEvents moves two major versions and its types are exposed] → The toolkit's own code compiled unchanged, but services that use the SDK directly should read its release notes.
- [Debezium 3.8 may change behavior that the tests do not cover] → Run the relay against a staging database before production. Compare published and read counters.
- [A downgraded relay may not understand offsets written by 3.8] → Not tested. Back up the offset table before upgrading.

## Migration Plan

1. Release `fix-cdc-relay-and-outbox-defects` and `harden-command-handling` first.
2. Merge this change and release it as 3.0.0.
3. Consuming services raise Spring Boot to 4.2.x and the toolkit together, and replace `spring-boot-starter-amqp` with `spring-boot-starter-rabbitmq` where they declare it.
4. For the CDC runtime, back up `outbox_schema.debezium_offset_storage`, then deploy. It resumes from the stored position.
5. To roll back, return to the last 2.x release and restore the offset table backup. Events relayed since the backup may be published again.
