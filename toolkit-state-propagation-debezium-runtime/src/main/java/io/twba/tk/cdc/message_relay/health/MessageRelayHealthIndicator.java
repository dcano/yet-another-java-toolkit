package io.twba.tk.cdc.message_relay.health;

import io.twba.tk.cdc.DebeziumMessageRelay;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Reports {@code DOWN} when the relay is not running. The application, its database and the broker can
 * all be healthy while no events are relayed, because the relay does not start again by itself.
 */
@Component
public class MessageRelayHealthIndicator implements HealthIndicator {

    private final DebeziumMessageRelay messageRelay;

    public MessageRelayHealthIndicator(DebeziumMessageRelay messageRelay) {
        this.messageRelay = messageRelay;
    }

    @Override
    public Health health() {
        if (messageRelay.isRunning()) {
            return Health.up().build();
        }
        return messageRelay.failure()
                .map(error -> Health.down(error).build())
                .orElseGet(() -> Health.down().build());
    }
}
