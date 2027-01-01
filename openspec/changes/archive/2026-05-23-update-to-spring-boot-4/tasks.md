# Tasks

## 1. Versions and dependency cleanup

- [x] 1.1 Raise `spring-boot.version` to 4.0.6 and `debezium.version` to 3.5.1.Final; verified in the root `pom.xml`
- [x] 1.2 Remove the unused `hypersistence-utils-hibernate-62` and springdoc entries; verified by searching all POM files
- [x] 1.3 Remove managed versions that the Spring Boot BOM already provides (security starter, Jakarta validation, transaction and EL, Testcontainers BOM); verified in the root `pom.xml`

## 2. Starters

- [x] 2.1 Replace `spring-boot-starter-web` with `spring-boot-starter-webmvc` in the CDC runtime and add the matching test starters; verified in its `pom.xml`
- [x] 2.2 Add the JPA, JDBC, and Flyway test starters to the outbox and event store modules; verified in their `pom.xml` files
- [x] 2.3 Adopt the Testcontainers 2.x artifact names; verified in the module POM files

## 3. Jackson 3

- [x] 3.1 Move the Jackson Maven coordinates to `tools.jackson`; verified by searching all POM files for `com.fasterxml`
- [x] 3.2 Migrate production code in `toolkit-core`, `toolkit-event-store-jdbc-postgres`, and `toolkit-autoconfiguration`; verified by searching for Jackson 2 imports, with none found
- [x] 3.3 Migrate test code in the outbox and event store modules; verified by the same search

## 4. Framework package moves

- [x] 4.1 Import `@EntityScan` from `org.springframework.boot.persistence.autoconfigure`; verified in `PersistenceConfigOutbox`
- [x] 4.2 Confirm `spring-boot-autoconfigure` still resolves in `toolkit-autoconfiguration`; verified by compiling the module

## 5. Release

- [x] 5.1 Correct the release workflow so the release type sets the released version; verified by the 1.0.0 release
- [x] 5.2 Confirm `spring-boot-properties-migrator` is absent from every released POM; verified by searching all POM files

## Not delivered

- Auto-discovery of `ToolkitAutoconfiguration`. It was optional in the plan. The README says the event store is wired by declaring the dependency, which does not hold without it.
- Running the integration tests as part of `./mvnw clean verify`, which the original acceptance criteria assumed. Classes ending in `IT` are not picked up; see design.md.
