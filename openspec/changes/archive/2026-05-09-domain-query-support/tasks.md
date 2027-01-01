# Tasks

## 1. Query model

- [x] 1.1 Add `DomainQuery<R>` and `DefaultDomainQuery<R>` with identifier, issue time, and name; verified through the sample query in `QueryBusInProcessTest`
- [x] 1.2 Add `QueryHandler<Q, R>`, which derives the query type it handles; verified by `QueryBusInProcessTest.shouldDispatchQueryAndReturnResult`

## 2. Query bus

- [x] 2.1 Add `QueryBus` and `QueryBusInProcess`; verified by `QueryBusInProcessTest.shouldDispatchQueryAndReturnResult`
- [x] 2.2 Fail dispatch when no handler is registered; verified by `QueryBusInProcessTest.shouldThrowWhenNoHandlerRegistered`
- [x] 2.3 Reject duplicate handlers at construction; verified by `QueryBusInProcessTest.shouldThrowOnDuplicateHandlerAtStartup`

## 3. Instrumentation

- [x] 3.1 Add `InstrumentationQueryHandlerDecorator` recording `twba.query.execution`; verified by `QueryBusInProcessTest.shouldRecordTimerWhenInstrumentationEnabled` and `shouldNotRecordTimerWhenInstrumentationDisabled`

## 4. Auto-configuration

- [x] 4.1 Register `QueryBusInProcess` in `ToolkitAutoconfiguration` when no `QueryBus` bean exists; verified by code inspection

## Not delivered

- The original spec asked for a null or blank query identifier to be rejected at construction. `DefaultDomainQuery` accepts both, so the behavior is left out of the `query-bus` spec.
- The original spec asked for a test that a consumer-defined `QueryBus` suppresses the auto-configured one. `toolkit-autoconfiguration` has no tests.
- No test covers error propagation from a handler or tenant-aware queries.
