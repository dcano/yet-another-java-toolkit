package io.twba.tk.cdc;

import io.cloudevents.CloudEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static io.twba.tk.event.TwbaCloudEvent.CLOUD_EVENT_AMQP_BINDING_PREFIX;
import static io.twba.tk.event.TwbaCloudEvent.CLOUD_EVENT_GENERATING_APP_NAME;
import static io.twba.tk.event.TwbaCloudEvent.CLOUD_EVENT_PARTITION_KEY;
import static io.twba.tk.event.TwbaCloudEvent.CLOUD_EVENT_SOURCE;
import static io.twba.tk.event.TwbaCloudEvent.CLOUD_EVENT_SUBJECT;
import static io.twba.tk.event.TwbaCloudEvent.CLOUD_EVENT_TENANT_ID;
import static io.twba.tk.event.TwbaCloudEvent.CLOUD_EVENT_TIMESTAMP;
import static io.twba.tk.event.TwbaCloudEvent.CLOUD_EVENT_TYPE;

/**
 * Publishes events to RabbitMQ. When the connection factory uses correlated publisher confirms,
 * {@link #publish(CloudEvent)} returns only after the broker has confirmed the message, and throws
 * if the broker refuses it or does not answer in time. Without confirms it returns as soon as the
 * message is sent, and a message that the broker refuses is lost without an error.
 */
public class MessagePublisherRabbitMq implements MessagePublisher {

    private static final Duration DEFAULT_CONFIRM_TIMEOUT = Duration.ofSeconds(5);

    private static final Logger log = LoggerFactory.getLogger(MessagePublisherRabbitMq.class);

    private final RabbitTemplate rabbitTemplate;
    private final Duration confirmTimeout;

    public MessagePublisherRabbitMq(RabbitTemplate rabbitTemplate) {
        this(rabbitTemplate, false);
    }

    public MessagePublisherRabbitMq(RabbitTemplate rabbitTemplate, boolean returnsEnabled) {
        this(rabbitTemplate, returnsEnabled, DEFAULT_CONFIRM_TIMEOUT);
    }

    public MessagePublisherRabbitMq(RabbitTemplate rabbitTemplate, boolean returnsEnabled, Duration confirmTimeout) {
        this.rabbitTemplate = rabbitTemplate;
        this.confirmTimeout = confirmTimeout;
        if (returnsEnabled) {
            rabbitTemplate.setMandatory(true);
            rabbitTemplate.setReturnsCallback(returned ->
                    log.error("Unroutable message returned by broker: exchange='{}', routingKey='{}', replyCode={}, replyText='{}', messageId='{}'",
                            returned.getExchange(),
                            returned.getRoutingKey(),
                            returned.getReplyCode(),
                            returned.getReplyText(),
                            returned.getMessage().getMessageProperties().getMessageId()));
        }
    }

    @Override
    public boolean publish(CloudEvent dispatchedMessage) {
        MessageProperties messageProperties = new MessageProperties();
        messageProperties.setContentType(MessageProperties.CONTENT_TYPE_JSON);

        CorrelationData correlation = new CorrelationData(dispatchedMessage.getId());
        rabbitTemplate.send("__MR__" + dispatchedMessage.getExtension(CLOUD_EVENT_GENERATING_APP_NAME),
                dispatchedMessage.getType(),
                toAmqpMessage(dispatchedMessage),
                correlation);

        if (rabbitTemplate.getConnectionFactory().isPublisherConfirms()) {
            awaitConfirm(correlation);
        }
        return true;
    }

    private void awaitConfirm(CorrelationData correlation) {
        try {
            CorrelationData.Confirm confirm = correlation.getFuture().get(confirmTimeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!confirm.ack()) {
                throw new AmqpException("The broker refused event " + correlation.getId() + ": " + confirm.reason());
            }
        } catch (TimeoutException | ExecutionException e) {
            throw new AmqpException("The broker did not confirm event " + correlation.getId() + " within " + confirmTimeout, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Interrupted while waiting for the broker to confirm event " + correlation.getId(), e);
        }
    }

    private static Message toAmqpMessage(CloudEvent dispatchedMessage) {
        return MessageBuilder.withBody(Objects.nonNull(dispatchedMessage.getData()) ? dispatchedMessage.getData().toBytes() : new byte[0])
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setMessageId(dispatchedMessage.getId())
                .setHeader(CLOUD_EVENT_AMQP_BINDING_PREFIX + CLOUD_EVENT_TYPE, dispatchedMessage.getType())
                .setHeader(CLOUD_EVENT_AMQP_BINDING_PREFIX + CLOUD_EVENT_TENANT_ID, dispatchedMessage.getExtension(CLOUD_EVENT_TENANT_ID))
                .setHeader(CLOUD_EVENT_AMQP_BINDING_PREFIX + CLOUD_EVENT_TIMESTAMP, dispatchedMessage.getExtension(CLOUD_EVENT_TIMESTAMP))
                .setHeader(CLOUD_EVENT_AMQP_BINDING_PREFIX + CLOUD_EVENT_PARTITION_KEY, dispatchedMessage.getExtension(CLOUD_EVENT_PARTITION_KEY))
                .setHeader(CLOUD_EVENT_AMQP_BINDING_PREFIX + CLOUD_EVENT_SUBJECT, dispatchedMessage.getSubject())
                .setHeader(CLOUD_EVENT_AMQP_BINDING_PREFIX + CLOUD_EVENT_SOURCE, dispatchedMessage.getSource().toString())
                .build();
    }

}
