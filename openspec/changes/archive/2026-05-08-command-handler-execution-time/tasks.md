# Tasks

## 1. Core instrumentation

- [x] 1.1 Add `micrometer-core` to `toolkit-core` as an optional dependency; verified in `toolkit-core/pom.xml`
- [x] 1.2 Add an `instrumentation.enabled` flag, default `false`, to `ToolkitProperties`; verified by the disabled case in `InstrumentationCommandHandlerDecoratorTest`
- [x] 1.3 Create `InstrumentationCommandHandlerDecorator`; verified by `InstrumentationCommandHandlerDecoratorTest` (enabled, handler throws, disabled, no registry, concurrent)

## 2. Bus wiring

- [x] 2.1 Add a `CommandBusInProcess` constructor taking `ToolkitProperties` and a nullable `MeterRegistry`, and always wrap the chain with the new decorator; verified by `CommandBusInProcessTest.shouldRecordTimerWhenInstrumentationEnabled`
- [x] 2.2 Keep the two existing constructors working unchanged; verified by `CommandBusInProcessTest.shouldExecuteCommands`

## 3. Auto-configuration

- [x] 3.1 Register `CommandBusInProcess` in `ToolkitAutoconfiguration`, conditional on a missing `CommandBus` and on its collaborators being present; verified by code inspection

## Not delivered

- No automated test covers the auto-configured bean or its conditions. `toolkit-autoconfiguration` has no tests.
- The disabled case asserts that no metric is recorded, but not that no log entry is written.
