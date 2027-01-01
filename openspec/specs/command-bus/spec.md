# command-bus Specification

## Purpose

Dispatches domain commands to their handlers inside a transaction and makes the execution time of each command observable to the service that hosts the bus.

## Requirements

### Requirement: Command execution is timed
When `io.twba.tk.properties.instrumentation.enabled` is `true`, the command bus SHALL record the wall-clock duration of every command it hands to a handler in a Micrometer timer named `twba.command.execution`, tagged `command` with the simple class name of the command.

#### Scenario: Successful command
- **WHEN** instrumentation is enabled and a command is handled successfully
- **THEN** the `twba.command.execution` timer for that command name has one more recording
- **AND** the recorded duration is greater than zero

#### Scenario: Concurrent commands
- **WHEN** two different commands are dispatched at the same time from different threads
- **THEN** each command is recorded under its own `command` tag
- **AND** neither measurement affects the other

#### Scenario: No meter registry available
- **WHEN** instrumentation is enabled but the service provides no meter registry
- **THEN** the command is handled normally
- **AND** no metric is recorded

### Requirement: Timing covers the whole transaction
The recorded duration SHALL cover the complete execution of the command: opening the transaction, running the handler, writing buffered events to the outbox, and committing or rolling back.

#### Scenario: Time spent committing is included
- **WHEN** a command is dispatched with instrumentation enabled
- **THEN** the recorded duration includes the time taken to commit the transaction, not only the time spent in the handler

### Requirement: Timing does not alter command outcomes
The command bus SHALL rethrow any exception raised while handling a command unchanged, and SHALL still record the duration of the failed command.

#### Scenario: Handler throws
- **WHEN** instrumentation is enabled and the handler throws an exception
- **THEN** the caller receives that same exception, neither wrapped nor swallowed
- **AND** the duration is recorded in `twba.command.execution`

### Requirement: Command duration is logged for diagnosis
When instrumentation is enabled, the command bus SHALL log the command's simple class name and its duration in milliseconds at DEBUG level.

#### Scenario: Debug logging active
- **WHEN** instrumentation is enabled, DEBUG logging is active, and a command finishes
- **THEN** a log entry states the command name and the elapsed milliseconds

### Requirement: Instrumentation is off by default
Command instrumentation SHALL be disabled unless `io.twba.tk.properties.instrumentation.enabled` is set to `true`. While disabled, the command bus SHALL handle commands normally and produce neither metrics nor timing logs.

#### Scenario: Property not set
- **WHEN** the service does not set the instrumentation property and dispatches a command
- **THEN** the command is handled normally
- **AND** no `twba.command.execution` timer is registered

### Requirement: Default command bus is replaceable
The toolkit configuration SHALL provide an in-process command bus when the service defines a transaction manager adapter and a domain event appender but no command bus of its own.

#### Scenario: Service has no command bus
- **WHEN** the toolkit configuration is loaded, both collaborators are present, and no command bus bean exists
- **THEN** an in-process command bus is available for injection

#### Scenario: Service defines its own command bus
- **WHEN** the service declares its own command bus bean
- **THEN** the toolkit does not create one
