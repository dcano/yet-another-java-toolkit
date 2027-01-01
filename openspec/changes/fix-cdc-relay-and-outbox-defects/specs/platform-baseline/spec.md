# Spec Delta

## ADDED Requirements

### Requirement: Jackson 2 is not needed at runtime
Toolkit features SHALL work in a service whose only JSON library is Jackson 3. The toolkit SHALL NOT depend on the service, or another library, bringing Jackson 2 onto the classpath.

#### Scenario: Writing to the outbox without Jackson 2
- **WHEN** a service with Jackson 3 and without Jackson 2 commits a transaction that appended a domain event
- **THEN** the event is stored in the outbox table with its payload and metadata as JSON
