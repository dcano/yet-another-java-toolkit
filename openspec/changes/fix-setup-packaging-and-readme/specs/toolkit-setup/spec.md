# Spec Delta

## Purpose

Describes what a service gets by adding the toolkit to its dependencies, so that a new service can start using it without knowing its internals.

## ADDED Requirements

### Requirement: The toolkit activates from its dependency
A Spring Boot service that depends on `toolkit-autoconfiguration` SHALL get the toolkit's default components without importing any configuration class. Components defined by the service SHALL take precedence.

#### Scenario: Service without its own query bus
- **WHEN** a service adds the dependency and defines no query bus
- **THEN** a query bus is available for injection

#### Scenario: Service with its own command bus
- **WHEN** a service adds the dependency and defines its own command bus
- **THEN** the toolkit does not create one

#### Scenario: Service that still imports the configuration
- **WHEN** a service that imports the toolkit configuration explicitly upgrades
- **THEN** it starts normally and each component exists once

### Requirement: Toolkit dependencies are complete
Every library that the toolkit needs at runtime SHALL reach the service through the toolkit's own dependencies.

#### Scenario: Service without metrics
- **WHEN** a service that does not use metrics adds the toolkit
- **THEN** it starts without adding any other library

### Requirement: Build tools are not passed on
Libraries that the toolkit needs only to compile SHALL NOT become dependencies of the service.

#### Scenario: Service without Lombok
- **WHEN** a service that does not declare Lombok adds the toolkit
- **THEN** Lombok is not among its dependencies

### Requirement: Runnable modules run on their own
The CDC runtime and the performance test application SHALL each be delivered as one archive that starts with `java -jar`.

#### Scenario: Starting the relay
- **WHEN** the relay archive is started with `java -jar` and the documented settings
- **THEN** the relay starts without any other files

### Requirement: The license is stated
The repository and every published toolkit artifact SHALL state that the toolkit is licensed under the MIT license.

#### Scenario: Recording the toolkit as third-party software
- **WHEN** a product scans the licenses of its dependencies
- **THEN** every toolkit artifact is reported with the MIT license
