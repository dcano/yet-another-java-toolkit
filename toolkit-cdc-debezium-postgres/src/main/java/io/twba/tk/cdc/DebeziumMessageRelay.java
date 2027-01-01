package io.twba.tk.cdc;

import io.debezium.embedded.Connect;
import io.debezium.engine.DebeziumEngine;
import io.debezium.engine.RecordChangeEvent;
import io.debezium.engine.format.ChangeEventFormat;
import org.apache.kafka.connect.data.Struct;
import org.apache.kafka.connect.source.SourceRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import static io.debezium.data.Envelope.FieldName.AFTER;

public class DebeziumMessageRelay implements MessageRelay {

    private static final Logger log = LoggerFactory.getLogger(DebeziumMessageRelay.class);

    private final Executor executor = Executors.newSingleThreadExecutor(r -> new Thread(r, "debezium-message-relay"));
    private final CdcRecordChangeConsumer recordChangeConsumer;
    private final DebeziumEngine<RecordChangeEvent<SourceRecord>> debeziumEngine;
    private volatile boolean running;
    private volatile Throwable failure;

    public DebeziumMessageRelay(DebeziumProperties debeziumProperties,
                                CdcRecordChangeConsumer recordChangeConsumer) {

        this(debeziumProperties, recordChangeConsumer, new DebeziumEngine.ConnectorCallback() {
            @Override
            public void connectorStarted() {
                log.info("Debezium connector started");
            }

            @Override
            public void connectorStopped() {
                log.info("Debezium connector stopped");
            }
        });

    }

    public DebeziumMessageRelay(DebeziumProperties debeziumProperties,
                                CdcRecordChangeConsumer recordChangeConsumer,
                                DebeziumEngine.ConnectorCallback connectorCallback) {
        this.debeziumEngine = DebeziumEngine.create(ChangeEventFormat.of(Connect.class))
                .using(DebeziumConfigurationProvider.outboxConnectorConfig(debeziumProperties).asProperties())
                .using(connectorCallback) //add connector callback to control connector state
                .using(this::handleCompletion)
                .notifying(this::handleChangeEvent)
                .build();
        this.recordChangeConsumer = recordChangeConsumer;
    }

    private void handleChangeEvent(RecordChangeEvent<SourceRecord> sourceRecordRecordChangeEvent)  {
        SourceRecord sourceRecord = sourceRecordRecordChangeEvent.record();
        Struct sourceRecordChangeValue= (Struct) sourceRecord.value();
        log.info("Received record - Key = '{}' value = '{}'", sourceRecord.key(), sourceRecord.value());
        Struct struct = (Struct) sourceRecordChangeValue.get(AFTER);
        recordChangeConsumer.accept(DebeziumCdcRecord.of(struct));
    }

    private void runEngine() {
        try {
            debeziumEngine.run();
        } catch (Throwable t) {
            handleCompletion(false, t.getMessage(), t);
            throw t;
        } finally {
            running = false;
        }
    }

    private void handleCompletion(boolean success, String message, Throwable error) {
        if (success) {
            log.info("Debezium engine finished");
            return;
        }
        failure = error;
        log.error("Debezium engine stopped, no more events are relayed until it is started again: {}", message, error);
    }

    /**
     * Whether the engine is running. It does not run again by itself once it has stopped.
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * The error that stopped the engine, or empty if it is running or was stopped on purpose.
     */
    public Optional<Throwable> failure() {
        return Optional.ofNullable(failure);
    }

    @Override
    public void start() {
        running = true;
        this.executor.execute(this::runEngine);
        log.info("Debezium CDC started");
    }

    @Override
    public void stop() throws IOException {
        if (this.debeziumEngine != null) {
            this.debeziumEngine.close();
        }
    }

    @Override
    public void close() throws Exception {
        stop();
    }
}
