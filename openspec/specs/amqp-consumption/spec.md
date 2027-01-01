# amqp-consumption Specification

## Purpose

Gives services that consume toolkit events from RabbitMQ a way to receive them as typed domain events and to dead-letter the messages they reject, without handling header names or queue arguments themselves.

## Requirements

### Requirement: Typed event deserialization
The toolkit SHALL provide a message converter that determines the domain event class from the `cloudEvents_type` header and deserializes the message body to that class.

#### Scenario: Listener with a typed parameter
- **WHEN** a listener uses the converter and a message arrives whose type is registered
- **THEN** the listener receives an instance of the matching event class
- **AND** the application code does not refer to the header name

### Requirement: Converter is explicit opt-in
The toolkit SHALL NOT register the converter automatically. Listeners that are not configured with it SHALL behave as they did before.

#### Scenario: Existing listener
- **WHEN** a service upgrades the toolkit without configuring the converter
- **THEN** its existing listeners receive messages exactly as before

### Requirement: Unresolvable messages are rejected visibly
The converter SHALL log a warning and raise a message conversion error when the type header is missing or blank, or when no event class is registered for the type.

#### Scenario: Missing or blank type header
- **WHEN** a message arrives without a `cloudEvents_type` header, or with a blank one
- **THEN** a warning is logged and a conversion error is raised

#### Scenario: Type not registered
- **WHEN** a message arrives whose type matches no registered event class
- **THEN** a warning naming the type is logged and a conversion error is raised

### Requirement: Converter only reads messages
The converter SHALL refuse to serialize outgoing messages.

#### Scenario: Used for sending
- **WHEN** the converter is asked to create a message from an object
- **THEN** it fails with an unsupported operation error

### Requirement: Event classes are registered by annotation
The toolkit SHALL provide an event registry that scans a base package chosen by the service and registers every class marked as an event definition. Each class SHALL be registered under its lowercased fully qualified name unless the definition declares another type. Lookups SHALL ignore case.

#### Scenario: Default type
- **WHEN** an annotated event class declares no explicit type
- **THEN** it is found under its lowercased fully qualified class name

#### Scenario: Explicit type
- **WHEN** an annotated event class declares a custom type
- **THEN** it is found under that type

#### Scenario: Class without the annotation
- **WHEN** a class in the scanned package is not annotated
- **THEN** it is not registered

### Requirement: Event types are unique in the registry
The event registry SHALL fail to start when two different classes in the scanned package resolve to the same event type.

#### Scenario: Conflicting definitions
- **WHEN** two annotated classes declare the same type
- **THEN** creating the registry fails with an error naming the type and both classes

### Requirement: Queue with dead-lettering in one step
The toolkit SHALL provide a builder that, given a queue name, produces the declarations for a durable main queue, a durable dead-letter exchange named `dlx.<queue>`, a durable dead-letter queue named `dlq.<queue>`, and the binding between them. The service SHALL be able to choose a different dead-letter exchange name.

#### Scenario: Default names
- **WHEN** a service declares the topology built for queue `orders`
- **THEN** the broker has the queues `orders` and `dlq.orders` and the exchange `dlx.orders`

#### Scenario: Message rejected without requeue
- **WHEN** a consumer rejects a message from the main queue without requeueing it
- **THEN** the message arrives in the dead-letter queue

#### Scenario: Custom dead-letter exchange
- **WHEN** the service supplies its own dead-letter exchange name
- **THEN** the main queue dead-letters to that exchange

### Requirement: Dead-letter topology is explicit opt-in
The toolkit SHALL NOT declare queues or dead-letter exchanges for a service that has not asked for them.

#### Scenario: Service manages its own queues
- **WHEN** a service does not use the builder
- **THEN** the toolkit declares no queue on its behalf
