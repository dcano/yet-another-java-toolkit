package io.twba.tk.cdc;

import io.cloudevents.CloudEvent;
import io.cloudevents.core.v1.CloudEventBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MessagePublisherRabbitMqTest {

    private final ConnectionFactory connectionFactory = mock(ConnectionFactory.class);
    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final MessagePublisher publisher = new MessagePublisherRabbitMq(rabbitTemplate, false, Duration.ofMillis(50));

    @Test
    void failsWhenTheBrokerDoesNotAnswerInTime() {
        when(rabbitTemplate.getConnectionFactory()).thenReturn(connectionFactory);
        when(connectionFactory.isPublisherConfirms()).thenReturn(true);

        assertThatThrownBy(() -> publisher.publish(event()))
                .isInstanceOf(AmqpException.class).hasMessageContaining("did not confirm event event-1");
    }

    @Test
    void doesNotWaitWhenConfirmsAreOff() {
        when(rabbitTemplate.getConnectionFactory()).thenReturn(connectionFactory);

        assertThat(publisher.publish(event())).isTrue();
    }

    private static CloudEvent event() {
        return new CloudEventBuilder().withId("event-1").withType("some.event").withSource(URI.create("app")).build();
    }
}
