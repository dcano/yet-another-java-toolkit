# Spec Delta

## MODIFIED Requirements

### Requirement: Spring Boot 4 is the supported platform
The toolkit SHALL be built and tested against Spring Boot 4.2.x and SHALL NOT offer a compatibility layer for Spring Boot 3.

#### Scenario: Service on Spring Boot 4
- **WHEN** a service running Spring Boot 4.2.x adds toolkit modules
- **THEN** the modules work with the framework versions managed by that Spring Boot release

#### Scenario: Service on an earlier Spring Boot 4 release
- **WHEN** a service is on Spring Boot 4.0 or 4.1
- **THEN** it must upgrade to Spring Boot 4.2 before using a toolkit release built for 4.2

#### Scenario: Service on Spring Boot 3
- **WHEN** a service is still on Spring Boot 3
- **THEN** it must upgrade to Spring Boot 4 before using toolkit 1.0.0 or later
