# query-bus Specification

## Purpose

Dispatches read-only domain queries to their handlers and returns typed results as a reactive stream, mirroring the command bus without its transactional and event-publishing behavior.

## Requirements

### Requirement: Typed query dispatch
The query bus SHALL route each query to the handler registered for that query's type and SHALL return the handler's results as a reactive stream of the result type declared by the query.

#### Scenario: Query with a registered handler
- **WHEN** a query is dispatched and a handler is registered for its type
- **THEN** the returned stream emits the results produced by that handler

### Requirement: Missing handlers are reported
The query bus SHALL fail a dispatch with an error that names the query type when no handler is registered for it.

#### Scenario: No handler registered
- **WHEN** a query is dispatched and no handler is registered for its type
- **THEN** the dispatch fails with an error containing the fully qualified name of the query type

### Requirement: One handler per query type
The query bus SHALL refuse to start when two handlers are registered for the same query type, with an error that names the type.

#### Scenario: Duplicate handlers
- **WHEN** the query bus is created with two handlers for the same query type
- **THEN** creation fails with an error naming the duplicated query type
- **AND** no query can be dispatched

### Requirement: Queries are identifiable
Every query SHALL expose a unique identifier, the instant it was issued, and its name. The base query provided by the toolkit SHALL fill these in when the query does not supply them.

#### Scenario: Query created without explicit identity
- **WHEN** a query extending the base query is created without an identifier or timestamp
- **THEN** it has a newly generated unique identifier
- **AND** its issue time is the moment of creation
- **AND** its name is its fully qualified class name

### Requirement: Queries have no side effects through the bus
The query bus SHALL NOT open a transaction, append domain events, or write to the outbox when dispatching a query.

#### Scenario: Dispatching a query
- **WHEN** a query is dispatched
- **THEN** the bus starts no transaction
- **AND** nothing is written to the outbox

### Requirement: Handler errors reach the caller
The query bus SHALL pass errors raised by a query handler to the caller unchanged.

#### Scenario: Handler stream fails
- **WHEN** the stream returned by a handler terminates with an error
- **THEN** the subscriber receives that same error

### Requirement: Query execution is timed
When `io.twba.tk.properties.instrumentation.enabled` is `true`, the query bus SHALL record the time from subscription until the result stream completes, fails, or is cancelled, in a Micrometer timer named `twba.query.execution`, tagged `query` with the simple class name of the query.

#### Scenario: Instrumentation enabled
- **WHEN** instrumentation is enabled and the results of a query are fully consumed
- **THEN** the `twba.query.execution` timer for that query name has one more recording

#### Scenario: Instrumentation disabled
- **WHEN** instrumentation is disabled and a query is dispatched
- **THEN** the query returns its results normally
- **AND** no `twba.query.execution` timer is registered

### Requirement: Tenant scoping of queries is opt-in
The query bus SHALL accept queries that carry no tenant. A query that declares itself tenant-aware SHALL reach its handler with its tenant identifier intact.

#### Scenario: Query without a tenant
- **WHEN** a query that is not tenant-aware is dispatched
- **THEN** it is handled normally

#### Scenario: Tenant-aware query
- **WHEN** a tenant-aware query is dispatched
- **THEN** its handler can read the tenant identifier from the query

### Requirement: Default query bus is replaceable
The toolkit configuration SHALL provide an in-process query bus when the service defines none.

#### Scenario: Service has no query bus
- **WHEN** the toolkit configuration is loaded and no query bus bean exists
- **THEN** an in-process query bus is available for injection

#### Scenario: Service defines its own query bus
- **WHEN** the service declares its own query bus bean
- **THEN** the toolkit does not create one
