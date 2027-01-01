# Spec Delta

## ADDED Requirements

### Requirement: Messages carry the correlation ID
Published messages SHALL carry the event's correlation ID in the `cloudEvents_correlationid` header.

#### Scenario: Event produced by a command
- **WHEN** an event whose outbox row has a correlation ID is published
- **THEN** the message header holds the same value

#### Scenario: Event without a correlation ID
- **WHEN** an event stored without a correlation ID is published
- **THEN** it is published normally, with no value in that header
