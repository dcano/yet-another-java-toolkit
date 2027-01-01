# Tasks

Do not start until `fix-cdc-relay-and-outbox-defects` is merged and archived. Tasks 3.2 and 5.1 rely on its integration tests.

## 1. Spring Boot and managed versions

- [ ] 1.1 Confirm that 4.2.1 is still the latest Spring Boot 4.2 release, and use the newest 4.2.x if it is not; verify on Maven Central
- [ ] 1.2 Set `spring-boot.version` to the release from 1.1; verify `toolkit-core` and `toolkit-event-store-jdbc-postgres` pass their tests
- [ ] 1.3 Remove the version properties and managed entries for the PostgreSQL driver, Commons Codec, Flyway, and Jakarta Inject; verify with `dependency:tree` that they resolve to the versions Spring Boot manages
- [ ] 1.4 Raise Lombok to 1.18.48, the compiler plugin to 3.16.0, and Failsafe to 3.6.1; verify all modules compile and the `*IT` classes still run. The CDC runtime test is expected to fail until 3.2, because Debezium 3.5.1 does not work with the newer Kafka version

## 2. RabbitMQ starter

- [ ] 2.1 Replace `spring-boot-starter-amqp` and its test starter with the `rabbitmq` equivalents in the publisher, CDC runtime, and performance test modules; verify no POM mentions the old starters and `MessagePublisherRabbitMqIT` passes
- [ ] 2.2 Update the starter name in the `README.md` section on consuming events; verify by searching the README for the old name

## 3. CloudEvents and Debezium

- [ ] 3.1 Raise the CloudEvents SDK to 5.1.0; verify `CloudEventRecordChangeConsumerTest` and `MessagePublisherRabbitMqIT` pass without changes to their assertions on headers and body
- [ ] 3.2 Raise Debezium to 3.8.0.Final and add `debezium-storage-common` to `toolkit-cdc-debezium-postgres`; verify the CDC runtime integration test passes, including the restart
- [ ] 3.3 Start the relay on the last 2.x release, stop it, insert a row, and start this version on the same database; verify the row is published once and earlier events are not repeated

## 4. Deprecations and documentation

- [ ] 4.1 Replace `RestTemplate` with `RestClient` in the performance test application; verify the build reports no removal warnings for it
- [ ] 4.2 Update the Spring Boot version in the `README.md` overview and requirements, and correct "CloudEvents 3.0", which names the old SDK version, to CloudEvents 1.0, the version of the specification; verify by reading both sections

## 5. Integration check

- [ ] 5.1 Run `./mvnw clean verify` from a clean checkout; verify all modules and integration tests pass
- [ ] 5.2 Search all sources and POM files for Jackson 2 core and databind; verify none are found

## Workflow follow-up

- Release as 3.0.0, together with `fix-setup-packaging-and-readme`, and add its changelog entry, listing Spring Boot 4.2, the RabbitMQ starter, and CloudEvents 5 under Breaking Changes.
