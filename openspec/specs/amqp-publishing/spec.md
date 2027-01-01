# amqp-publishing Specification

## Purpose

Defines how domain events relayed from the outbox are addressed and published to RabbitMQ, so that consumers can bind to them reliably and delivery problems do not go unnoticed.

## Requirements

### Requirement: Exchange and routing key convention
The relay SHALL publish each domain event to the topic exchange `__MR__<application name>`, where the application name is the one the producing service recorded with the event, using the event type as routing key. Unless the producer sets a custom type, the event type SHALL be the lowercased fully qualified class name of the event.

#### Scenario: Consumer bound with the matching exchange and key
- **WHEN** service `order-management` emits `com.acme.orders.events.OrderPlaced` and a queue is bound to `__MR__order-management` with key `com.acme.orders.events.orderplaced`
- **THEN** the queue receives the message

#### Scenario: Consumer bound with the wrong application name
- **WHEN** a queue is bound to an exchange whose name does not match the producer's application name
- **THEN** the queue receives nothing
- **AND** no error is raised when the consumer starts

### Requirement: CloudEvents binary content mode
Published messages SHALL carry the CloudEvents attributes as AMQP headers prefixed with `cloudEvents_`, and the message body SHALL contain only the event payload as JSON.

#### Scenario: Inspecting a published message
- **WHEN** a domain event is published
- **THEN** the `cloudEvents_type` header holds the event type
- **AND** the body holds the event payload without an envelope

### Requirement: Relay declares its exchange
The CDC relay SHALL declare the topic exchange `__MR__<cdc.service-name>` as durable and not auto-deleted when it connects to the broker, in every environment.

#### Scenario: Relay starts before any consumer
- **WHEN** the relay connects to a broker where no consumer has declared the exchange
- **THEN** the exchange exists before the first event is published
- **AND** publishing does not fail because of a missing exchange

### Requirement: Unroutable messages can be reported
When `cdc.publisher-returns` is `true`, the relay SHALL log an ERROR entry for every message the broker returns as unroutable, including the exchange, the routing key, and the broker's reply text.

#### Scenario: No queue matches
- **WHEN** publisher returns are enabled and an event is published to an exchange with no matching binding
- **THEN** an ERROR entry names the exchange, the routing key, and the broker's reply text

### Requirement: Unroutable message reporting is opt-in
Reporting of unroutable messages SHALL be disabled unless `cdc.publisher-returns` is set to `true`.

#### Scenario: Property not set
- **WHEN** the property is not set and an event is published that no queue matches
- **THEN** the broker discards the message
- **AND** nothing is logged about it
