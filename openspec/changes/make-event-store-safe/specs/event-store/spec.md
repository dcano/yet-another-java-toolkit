# Spec Delta

## Purpose

Stores the events of each aggregate as an ordered history and returns them so that the aggregate can be rebuilt, without losing or mixing events when several users or tenants work at the same time.

## ADDED Requirements

### Requirement: Events of an aggregate are numbered consecutively
Each event SHALL get a version equal to the number of events recorded for its aggregate before it. An aggregate that has just been rebuilt SHALL therefore have the number of its stored events as its version.

#### Scenario: New aggregate
- **WHEN** a new aggregate records three events
- **THEN** they get versions 0, 1, and 2

#### Scenario: Rebuilt aggregate
- **WHEN** an aggregate rebuilt from three stored events records two more
- **THEN** they get versions 3 and 4

### Requirement: Each version is stored once
The event store SHALL accept only one event for each combination of tenant, aggregate type, aggregate ID, and version. Events without a tenant SHALL be treated as belonging to one common tenant.

#### Scenario: Two users change the same aggregate
- **WHEN** two writers append an event with the same version to the same aggregate
- **THEN** one succeeds
- **AND** the other receives a concurrency error that can be told apart from other event store errors

#### Scenario: Same aggregate ID in two tenants
- **WHEN** two tenants each store version 0 of an aggregate with the same type and ID
- **THEN** both events are stored

### Requirement: An append is all or nothing
When any event in an append is rejected, the event store SHALL store none of them, whether or not a transaction is active.

#### Scenario: Conflict in the middle of a batch
- **WHEN** three events are appended and the second conflicts with a stored version
- **THEN** none of the three is stored

### Requirement: The event store takes part in the service's transaction
Appending and reading SHALL use the transaction that is active on the calling thread.

#### Scenario: Rollback
- **WHEN** events are appended inside a transaction that is rolled back
- **THEN** they are not in the event store

#### Scenario: Together with other changes
- **WHEN** a command stores an entity through JPA and appends events
- **THEN** both are saved, or neither is

### Requirement: The event store recovers from lost connections
Losing a database connection SHALL NOT stop the event store from working once the database is available again.

#### Scenario: Connection dropped by the server
- **WHEN** the database closes the connections of the service, and events are read after the connection pool has recovered
- **THEN** the events are returned, without restarting the service

### Requirement: Reads are limited to one tenant
Reading the events of an aggregate SHALL require the tenant and SHALL return only events of that tenant. Reading without a tenant SHALL return only events stored without one.

#### Scenario: Same aggregate ID in two tenants
- **WHEN** two tenants have an aggregate with the same type and ID, and the events of one are read
- **THEN** no event of the other tenant is returned

### Requirement: Events read back are complete
An event returned by the event store SHALL have the same aggregate type, aggregate ID, version, event type, event ID, occurrence date, and tenant as when it was stored.

#### Scenario: Reading a stored event
- **WHEN** an event with version 7 is stored and read back
- **THEN** all of these values equal the original ones
