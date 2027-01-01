# Spec Delta

## ADDED Requirements

### Requirement: Events of a failed command are discarded
The command bus SHALL publish a command's events only if the command succeeds. Events buffered by a failed command, or by a save that failed, SHALL NOT be published by that command or by any later one.

#### Scenario: Failed command followed by a valid one
- **WHEN** a command fails after its aggregate was passed to an event-appending method, and a valid command then runs on the same thread
- **THEN** the outbox contains the events of the valid command only

#### Scenario: Handler recovers from a failed save
- **WHEN** an event-appending method throws and the handler catches the error and completes
- **THEN** the events of the aggregate that was not saved are not published

### Requirement: Events appended outside a command are not published by a later command
Events buffered on a thread while no command was running SHALL NOT be published by the next command on that thread. The command bus SHALL log a warning that states how many events it dropped.

#### Scenario: Save outside a command
- **WHEN** an event-appending method is called outside a command, and a command then runs on the same thread
- **THEN** only the events of that command are written to the outbox
- **AND** a warning states how many events were dropped

### Requirement: A finished command leaves no open transaction
When a command ends, successfully or with any exception or error, its transaction SHALL be committed or rolled back and detached from the thread.

#### Scenario: Handler throws an error
- **WHEN** a handler throws a `StackOverflowError`, and a valid command then runs on the same thread
- **THEN** the changes of the first command are rolled back
- **AND** the changes of the second command are saved

### Requirement: Callers receive the original error
The command bus SHALL give the caller the error that made the command fail. An error raised while cleaning up SHALL NOT replace it.

#### Scenario: Two commands change the same record
- **WHEN** a commit fails because another transaction changed the same record
- **THEN** the caller receives the concurrency error reported by the persistence layer

#### Scenario: Transaction cannot start
- **WHEN** no database connection is available
- **THEN** the caller receives the error that explains why the transaction could not start

#### Scenario: Rollback also fails
- **WHEN** a handler fails and the rollback fails too
- **THEN** the caller receives the handler's error, with the rollback error attached to it

### Requirement: Nested commands are rejected
The command bus SHALL reject a command pushed while another command is being handled on the same thread. The error SHALL name both commands.

#### Scenario: Handler pushes another command
- **WHEN** a handler pushes a second command and does not catch the resulting error
- **THEN** the second command is not handled
- **AND** the first command is rolled back
- **AND** later commands on that thread work normally

### Requirement: Unknown commands are rejected
The command bus SHALL raise an error that names the command when no handler is registered for it.

#### Scenario: No handler registered
- **WHEN** a command without a registered handler is pushed
- **THEN** the caller receives an error naming the command

### Requirement: Each command has one handler
The command bus SHALL fail to start when two handlers are registered for the same command.

#### Scenario: Duplicate handlers
- **WHEN** a service registers two handlers for the same command
- **THEN** creating the command bus fails with an error naming the command

### Requirement: Events carry the identifier of their command
Every event a command publishes SHALL be stored in the outbox with the command's unique identifier as its correlation ID.

#### Scenario: Command with events
- **WHEN** a command that records two events succeeds
- **THEN** both outbox rows have the command's identifier as correlation ID

#### Scenario: Command without events
- **WHEN** a command that records no events is handled
- **THEN** it succeeds and nothing is written to the outbox

### Requirement: Transaction settings are configurable
A service SHALL be able to choose the isolation level and timeout of command transactions. Without a choice, they SHALL be repeatable read and 10 seconds.

#### Scenario: Custom settings
- **WHEN** a service configures read committed isolation and a 30-second timeout
- **THEN** command transactions use those settings

#### Scenario: Default settings
- **WHEN** a service configures nothing
- **THEN** command transactions use repeatable read isolation and a 10-second timeout
