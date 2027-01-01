# platform-baseline Specification

## Purpose

Defines the platform generation the toolkit is built for, so consuming services know which framework and JSON library versions they need before adopting a release.

## Requirements

### Requirement: Spring Boot 4 is the supported platform
The toolkit SHALL be built and tested against Spring Boot 4.0.x and SHALL NOT offer a compatibility layer for Spring Boot 3.

#### Scenario: Service on Spring Boot 4
- **WHEN** a service running Spring Boot 4.0.x adds toolkit modules
- **THEN** the modules work with the framework versions managed by that Spring Boot release

#### Scenario: Service on Spring Boot 3
- **WHEN** a service is still on Spring Boot 3
- **THEN** it must upgrade to Spring Boot 4 before using toolkit 1.0.0 or later

### Requirement: JSON handling uses Jackson 3
Every public toolkit API that accepts a JSON mapper SHALL accept the Jackson 3 type, and the toolkit's own code SHALL NOT use the Jackson 2 core or databind packages. Jackson annotations, whose package did not change between versions, are exempt.

#### Scenario: Passing the application's JSON mapper
- **WHEN** a service passes the Jackson 3 mapper auto-configured by Spring Boot 4 to a toolkit component
- **THEN** the component accepts it without conversion

#### Scenario: Checking toolkit code for Jackson 2
- **WHEN** production and test sources are searched for imports of `com.fasterxml.jackson.core` or `com.fasterxml.jackson.databind`
- **THEN** none are found
