# Tasks

## 1. Exchange declaration

- [x] 1.1 Remove the `dev` profile restriction and declare the exchange as durable and not auto-deleted; verified in `RabbitMqTopologyConfiguration`

## 2. Publisher returns

- [x] 2.1 Add `cdc.publisher-returns`, default `false`; verified in `MessageRelayProps`
- [x] 2.2 Enable the mandatory flag and log returned messages at ERROR; verified by `MessagePublisherRabbitMqIT.unroutableMessageTriggersReturnsCallbackAndLogsError`
- [x] 2.3 Enable returns on the relay's connection factory from the same property; verified in `DebeziumConfiguration`

## 3. Typed consumption

- [x] 3.1 Add `@EventDefinition`, `EventRegistry`, and `EventRegistryReflection`; verified by `EventRegistryTest`
- [x] 3.2 Add `CloudEventMessageConverter`; verified by `CloudEventMessageConverterTest`
- [x] 3.3 Confirm a published event reaches a consumer as a typed object; verified by `MessagePublisherRabbitMqIT.consumerDeserializesPublishedEventViaCloudEventMessageConverter`

## 4. Dead-letter topology

- [x] 4.1 Add `ToolkitQueueBuilder`; verified by `MessagePublisherRabbitMqIT.toolkitQueueBuilderDeclaresTopologyOnBroker` and `nackedMessageIsRoutedToDeadLetterQueue`

## 5. Documentation

- [x] 5.1 Document the naming convention, the silent failure, the converter, and the queue builder; verified in `README.md`, section "Consuming Events from RabbitMQ"

## Not delivered

- Correlated publisher confirms. The original spec listed them as optional, to be configurable.
- Reporting a missing exchange through the toolkit's own log entry. Returns cover only messages that reach an existing exchange.
- A test that the relay declares its exchange at startup. The plan judged it unnecessary.
- Tests for duplicate event types and for a custom dead-letter exchange name.
- Running `MessagePublisherRabbitMqIT` in the build. `./mvnw clean verify` skips classes ending in `IT`. The five tests pass when run explicitly (checked on 2027-01-01).
