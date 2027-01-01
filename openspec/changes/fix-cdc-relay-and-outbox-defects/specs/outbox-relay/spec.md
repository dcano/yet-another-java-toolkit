# Spec Delta

## ADDED Requirements

### Requirement: CDC runtime starts from its documented configuration
The CDC runtime SHALL start and begin relaying when it is given the documented `CDC_*` settings and a RabbitMQ connection, and the outbox table exists in the source database. It SHALL NOT require the operator to supply additional application components.

#### Scenario: First start
- **WHEN** the runtime is started with the documented settings against a database that contains the outbox table
- **THEN** it starts without errors
- **AND** a row inserted into the outbox afterwards is published to RabbitMQ

### Requirement: Undelivered events are published after a restart
When the relay cannot deliver an event, it SHALL stop instead of going on with later events. Once the cause is removed and the relay restarted, it SHALL publish that event and the ones after it, in their original order.

#### Scenario: Broker comes back
- **WHEN** an event could not be delivered because the broker was down, another event is written, the broker comes back, and the relay is restarted
- **THEN** both events are published, the older one first

### Requirement: Health shows whether the relay is working
The CDC runtime SHALL report its health as `DOWN` from the moment it stops relaying until it is restarted, even if the database and the broker are available.

#### Scenario: Relay is working
- **WHEN** the relay is running and its database and broker are available
- **THEN** the health endpoint reports `UP`

#### Scenario: Relay stopped and broker recovered
- **WHEN** the relay stopped because the broker was unavailable, and the broker is available again
- **THEN** the health endpoint still reports `DOWN`

## MODIFIED Requirements

### Requirement: Rows survive a failed publish
The relay SHALL NOT delete an outbox row until the broker has confirmed the message for that row, so that the event is not lost.

#### Scenario: Broker unavailable
- **WHEN** publishing the message for an outbox row fails with an error
- **THEN** the row remains in the outbox table

#### Scenario: Broker refuses the message
- **WHEN** the broker rejects the message, for example because the queue is full or the exchange does not exist
- **THEN** the row remains in the outbox table

#### Scenario: No answer from the broker
- **WHEN** the broker neither confirms nor rejects the message in time
- **THEN** the row remains in the outbox table
