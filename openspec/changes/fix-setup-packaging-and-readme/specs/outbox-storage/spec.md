# Spec Delta

## Purpose

Defines how a service's domain events are stored in the outbox table, where the relay and other readers pick them up.

## ADDED Requirements

### Requirement: Partition numbers are within the configured range
Each outbox row SHALL have a partition number from 0 up to, but not including, the configured number of partitions. Events with the same partition key SHALL get the same number.

#### Scenario: Any partition key
- **WHEN** events with many different partition keys are stored with 4 partitions configured
- **THEN** every partition number is 0, 1, 2, or 3

#### Scenario: Event without a partition key
- **WHEN** an event without a partition key is stored
- **THEN** it is stored in partition 0
