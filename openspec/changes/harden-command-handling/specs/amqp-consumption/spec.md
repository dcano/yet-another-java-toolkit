# Spec Delta

## ADDED Requirements

### Requirement: Deserialized events keep their identity
A deserialized event SHALL have the event ID, occurrence date, and tenant that the producer gave it, whether its class has a constructor without arguments or one that takes the values. This SHALL NOT depend on how the service configures its JSON mapper.

#### Scenario: Event class with a constructor without arguments
- **WHEN** a listener receives an event whose class has a constructor without arguments
- **THEN** the event ID, occurrence date, and tenant equal those in the message body

#### Scenario: The same message delivered twice
- **WHEN** the same message is delivered twice
- **THEN** both deliveries produce events with the same event ID
