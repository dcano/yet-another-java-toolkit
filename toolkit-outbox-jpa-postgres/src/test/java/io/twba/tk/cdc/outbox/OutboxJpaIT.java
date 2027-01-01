package io.twba.tk.cdc.outbox;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import io.twba.tk.cdc.OutboxMessage;
import io.twba.tk.cdc.outbox.config.PersistenceConfigOutbox;
import io.twba.tk.cdc.outbox.jpa.OutboxMessageEntity;
import io.twba.tk.cdc.outbox.jpa.OutboxMessageRepositoryJpaHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.NoSuchElementException;

import static io.twba.tk.cdc.outbox.OutboxMessages.randomOutboxMessage;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Testcontainers
@ContextConfiguration(classes = {PersistenceConfigOutbox.class, TestAppConfig.class})
@DataJpaTest
// No surrounding test transaction: it would hide writes that are never flushed and deletes that open none.
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class OutboxJpaIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    public OutboxJpa outboxJpa;

    @Autowired
    public OutboxCleanerJpa outboxCleanerJpa;

    @Autowired
    public OutboxMessageRepositoryJpaHelper helper;

    @Container
    public static PostgreSQLContainer container = new PostgreSQLContainer("postgres:latest")
            .withDatabaseName("outbox_db")
            .withUsername("sa")
            .withPassword("sa");


    @DynamicPropertySource
    public static void overrideProperties(DynamicPropertyRegistry registry){
        registry.add("spring.datasource.url", container::getJdbcUrl);
        registry.add("spring.datasource.username", container::getUsername);
        registry.add("spring.datasource.password", container::getPassword);
        registry.add("spring.datasource.driver-class-name", container::getDriverClassName);
    }

    @Test
    public void shouldPersistsMessageInOutboxDatabase() throws JacksonException {
        OutboxMessage expectedMessage = randomOutboxMessage();
        outboxJpa.appendMessage(expectedMessage);
        OutboxMessageEntity actualMessage = helper.findById(expectedMessage.uuid()).orElseThrow(NoSuchElementException::new);
        assertAll("Store outbox message in postgres database",
                () -> assertEquals(expectedMessage.epoch(), actualMessage.getEpoch()),
                () -> assertEquals(expectedMessage.uuid(), actualMessage.getUuid()),
                () -> assertEquals(JSON.readTree(expectedMessage.payload()), JSON.readTree(actualMessage.getPayload())),
                () -> assertEquals(JSON.readTree(expectedMessage.header()), JSON.readTree(actualMessage.getMetadata())));
    }

    @Test
    public void shouldDeleteOutboxRowAfterSuccessfulRelay() throws JacksonException {
        OutboxMessage message = randomOutboxMessage();
        outboxJpa.appendMessage(message);

        outboxCleanerJpa.deleteByUuid(message.uuid());

        assertFalse(helper.findById(message.uuid()).isPresent(), "Row must be deleted after relay");
    }

    @Test
    public void shouldNotThrowWhenDeletingNonExistentRow() {
        assertThatCode(() -> outboxCleanerJpa.deleteByUuid("non-existent-uuid"))
                .doesNotThrowAnyException();
    }

}
