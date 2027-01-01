# Tasks

Checked items were implemented and released in v2.1.0. The runtime does not work as intended; see "Known defects" in design.md.

## 1. Cleanup port and adapter

- [x] 1.1 Add the `OutboxCleaner` port to `toolkit-core`; verified by code inspection
- [x] 1.2 Implement it in `toolkit-outbox-jpa-postgres` with a delete query by identifier; verified with a mocked repository by `OutboxCleanerJpaTest`

## 2. Relay

- [x] 2.1 Delete the row after a successful publish; verified with a mocked cleaner by `CloudEventRecordChangeConsumerTest.deletesOutboxRowAfterSuccessfulPublish`
- [x] 2.2 Keep the row when publishing fails; verified by `CloudEventRecordChangeConsumerTest.doesNotDeleteOutboxRowWhenPublishFails`
- [x] 2.3 Set `snapshot.mode` to `no_data` and remove `snapshot.include.collection.list`; verified in `DebeziumConfigurationProvider`

## 3. CDC runtime

- [x] 3.1 Inject the cleaner into the record consumer; verified in `DebeziumConfiguration`
- [x] 3.2 Configure a data source and the JDBC offset store; verified in `application.yaml`

## Not delivered

- A CDC runtime that starts, working deletion on the relay's own thread, and restarting with an existing offset table; see design.md.
- The integration test the original spec asked for: insert a row, let the relay process it, then check that the row is gone and the message reached RabbitMQ. It would have caught the first defect.
- A test asserting that the connector configuration includes `snapshot.mode=no_data`.
