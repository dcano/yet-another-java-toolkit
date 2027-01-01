package io.twba.tk.cdc.message_relay.config;

import io.twba.tk.cdc.CdcRecordChangeConsumer;
import io.twba.tk.cdc.CloudEventRecordChangeConsumer;
import io.twba.tk.cdc.DebeziumMessageRelay;
import io.twba.tk.cdc.DebeziumProperties;
import io.twba.tk.cdc.MessagePublisher;
import io.twba.tk.cdc.MessagePublisherRabbitMq;
import io.twba.tk.cdc.MessageRelayProps;
import io.twba.tk.cdc.OutboxCleaner;
import io.twba.tk.cdc.outbox.OutboxCleanerJpa;
import io.twba.tk.cdc.outbox.jpa.OutboxMessageEntity;
import io.twba.tk.cdc.outbox.jpa.OutboxMessageRepositoryJpaHelper;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

// Only the persistence package: the outbox writer next to it needs settings that a relay does not have.
@Configuration
@EntityScan(basePackageClasses = OutboxMessageEntity.class)
@EnableJpaRepositories(basePackageClasses = OutboxMessageRepositoryJpaHelper.class)
public class DebeziumConfiguration {

    @Bean
    @ConfigurationProperties(prefix = "debezium")
    public DebeziumProperties debeziumProperties() {
        return new DebeziumProperties();
    }

    @Bean
    public MessagePublisher messagePublisher(@Autowired RabbitTemplate rabbitTemplate,
                                             @Autowired CachingConnectionFactory connectionFactory,
                                             @Autowired MessageRelayProps messageRelayProps) {
        boolean returnsEnabled = messageRelayProps.isPublisherReturns();
        // Set here and not as a property: without confirms, a message that the broker refuses would be
        // lost, because its outbox row is deleted after publishing.
        connectionFactory.setPublisherConfirmType(CachingConnectionFactory.ConfirmType.CORRELATED);
        // ReturnsCallback only fires when the connection factory has publisher returns enabled.
        if (returnsEnabled) {
            connectionFactory.setPublisherReturns(true);
        }
        return new MessagePublisherRabbitMq(rabbitTemplate, returnsEnabled);
    }

    @Bean
    public OutboxCleaner outboxCleaner(OutboxMessageRepositoryJpaHelper outboxRepository) {
        return new OutboxCleanerJpa(outboxRepository);
    }

    @Bean
    public DebeziumMessageRelay debeziumMessageRelay(@Autowired DebeziumProperties debeziumProperties,
                                             @Autowired CdcRecordChangeConsumer cdcRecordChangeConsumer) {
        return new DebeziumMessageRelay(debeziumProperties, cdcRecordChangeConsumer);
    }

    @Bean
    public CdcRecordChangeConsumer cdcRecordChangeConsumer(@Autowired MessagePublisher messagePublisher,
                                                           @Autowired(required = false) MeterRegistry meterRegistry,
                                                           @Autowired OutboxCleaner outboxCleaner) {
        return new CloudEventRecordChangeConsumer(messagePublisher, meterRegistry, outboxCleaner);
    }
}
