package io.twba.tk.cdc.message_relay;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Runs the real application, with its shipped configuration, from outbox row to RabbitMQ message.
 */
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class StatePropagationDebeziumAppIT {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final String RELAY_USER = "cdc_relay";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:latest")
            .withCommand("postgres -c wal_level=logical");

    @Container
    static final RabbitMQContainer RABBIT = new RabbitMQContainer(DockerImageName.parse("rabbitmq:3.13-management"));

    private final String database = "db_" + UUID.randomUUID().toString().replace("-", "");
    private final String serviceName = "service-" + UUID.randomUUID();
    private final String queue = "queue-" + UUID.randomUUID();

    private JdbcTemplate jdbc;
    private CachingConnectionFactory connectionFactory;
    private RabbitTemplate rabbit;
    private ConfigurableApplicationContext relay;

    @BeforeEach
    void createDatabaseAndQueue() {
        new JdbcTemplate(dataSource(POSTGRES.getDatabaseName())).execute("create database " + database);
        Flyway.configure().dataSource(dataSource(database)).locations("classpath:db/migration").load().migrate();
        jdbc = new JdbcTemplate(dataSource(database));
        grantDocumentedPrivileges();

        connectionFactory = new CachingConnectionFactory(RABBIT.getHost(), RABBIT.getAmqpPort());
        connectionFactory.setUsername(RABBIT.getAdminUsername());
        connectionFactory.setPassword(RABBIT.getAdminPassword());
        rabbit = new RabbitTemplate(connectionFactory);
        bindQueue(serviceName, new Queue(queue));
    }

    @AfterEach
    void stopRelayAndReleaseReplicationSlot() {
        stopRelay();
        connectionFactory.destroy();
        // The slot name is unique in the server, so the next test needs it back.
        await().atMost(TIMEOUT).until(() -> !slotIsActive());
        jdbc.queryForList("select pg_drop_replication_slot(slot_name) from pg_replication_slots");
    }

    @Test
    void relaysOutboxRowAndDeletesIt() {
        startRelay();

        insertEvent("event-1");

        assertReceived(queue, "event-1");
        awaitOutbox();
    }

    @Test
    void resumesAfterRestartWithoutRepeatingEvents(CapturedOutput output) {
        startRelay();
        insertEvent("event-1");
        assertReceived(queue, "event-1");
        awaitOutbox();

        stopRelay();
        insertEvent("offline");
        startRelay();
        insertEvent("event-2");

        assertReceived(queue, "offline", "event-2");
        awaitOutbox();
        assertThat(output).doesNotContainIgnoringCase("deprecated config option");
    }

    @Test
    void firstStartSkipsExistingRows() {
        insertEvent("before-first-start");

        startRelay();
        insertEvent("after-first-start");

        assertReceived(queue, "after-first-start");
        awaitOutbox("before-first-start");
    }

    @Test
    void keepsEventWhenExchangeIsMissing() {
        String producer = "other-" + UUID.randomUUID();
        startRelay();

        insertEvent("undeliverable", producer);

        assertOutboxKeeps("undeliverable");

        String lateQueue = "queue-" + UUID.randomUUID();
        bindQueue(producer, new Queue(lateQueue));
        stopRelay();
        startRelay();

        assertReceived(lateQueue, "undeliverable");
        awaitOutbox();
    }

    @Test
    void keepsEventWhenQueueRejectsIt() {
        String producer = "full-" + UUID.randomUUID();
        String fullQueue = "queue-" + UUID.randomUUID();
        bindQueue(producer, QueueBuilder.durable(fullQueue).maxLength(1L)
                .overflow(QueueBuilder.Overflow.rejectPublish).build());
        rabbit.convertAndSend(fullQueue, "filler");
        startRelay();

        insertEvent("rejected", producer);

        assertOutboxKeeps("rejected");

        // Deleting the row does not skip the event: the relay reads the replication log, not the table.
        jdbc.update("delete from outbox_schema.outbox");
        assertThat(rabbit.receive(fullQueue)).isNotNull();
        stopRelay();
        startRelay();

        assertReceived(fullQueue, "rejected");
    }

    @Test
    void reportsDownAfterBrokerOutageUntilRestarted() throws Exception {
        startRelay();
        insertEvent("before-outage");
        assertReceived(queue, "before-outage");
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(health("")).contains("\"UP\""));

        RABBIT.execInContainer("rabbitmqctl", "stop_app");
        try {
            insertEvent("during-outage");
            await().atMost(TIMEOUT).until(() -> !slotIsActive());
        } finally {
            RABBIT.execInContainer("rabbitmqctl", "start_app");
        }
        insertEvent("after-outage");
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(health("/rabbit")).contains("\"UP\""));

        assertThat(health("")).contains("\"DOWN\"");
        assertThat(health("/liveness")).contains("\"UP\"");
        awaitOutbox("after-outage", "during-outage");

        stopRelay();
        startRelay();

        assertReceived(queue, "during-outage", "after-outage");
        awaitOutbox();
        assertThat(health("")).contains("\"UP\"");
    }

    /**
     * The statements in the README section on the CDC runtime. Keep both in step.
     */
    private void grantDocumentedPrivileges() {
        if (jdbc.queryForList("select 1 from pg_roles where rolname = ?", RELAY_USER).isEmpty()) {
            jdbc.execute("create role cdc_relay login replication password 'cdc_relay'");
        }
        jdbc.execute("grant usage, create on schema outbox_schema to cdc_relay");
        jdbc.execute("grant select, delete on outbox_schema.outbox to cdc_relay");
        jdbc.execute("create publication dbz_publication for table outbox_schema.outbox");
    }

    private void startRelay() {
        List<String> arguments = new ArrayList<>(List.of(
                "--CDC_HOST=" + POSTGRES.getHost(),
                "--CDC_DB_NAME=" + database,
                "--CDC_DB_USER=" + RELAY_USER,
                "--CDC_DB_PASSWORD=" + RELAY_USER,
                "--CDC_SERVICE_NAME=" + serviceName,
                "--spring.rabbitmq.host=" + RABBIT.getHost(),
                "--spring.rabbitmq.port=" + RABBIT.getAmqpPort(),
                "--spring.rabbitmq.username=" + RABBIT.getAdminUsername(),
                "--spring.rabbitmq.password=" + RABBIT.getAdminPassword(),
                "--management.endpoint.health.show-components=always",
                "--management.endpoint.health.probes.enabled=true",
                "--server.port=0"));
        arguments.addAll(shippedSettingsWithMappedPort());
        relay = SpringApplication.run(StatePropagationDebeziumApp.class, arguments.toArray(String[]::new));
        // Rows inserted before the slot exists would count as existing rows and be skipped.
        await().atMost(TIMEOUT).until(this::slotIsActive);
    }

    private void stopRelay() {
        if (relay != null) {
            relay.close();
            relay = null;
        }
    }

    /**
     * The shipped configuration expects PostgreSQL on port 5432. Only the port is replaced, so that
     * everything else in it is tested as it is delivered.
     */
    private static List<String> shippedSettingsWithMappedPort() {
        List<String> settings = new ArrayList<>();
        try {
            for (PropertySource<?> source : new YamlPropertySourceLoader().load("shipped", new ClassPathResource("application.yaml"))) {
                for (String name : ((EnumerablePropertySource<?>) source).getPropertyNames()) {
                    String value = String.valueOf(source.getProperty(name));
                    if (value.contains("5432")) {
                        settings.add("--" + name + "=" + value.replace("5432", String.valueOf(POSTGRES.getMappedPort(5432))));
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        assertThat(settings).hasSize(3);
        return settings;
    }

    private void insertEvent(String uuid) {
        insertEvent(uuid, serviceName);
    }

    private void insertEvent(String uuid, String source) {
        jdbc.update("""
                insert into outbox_schema.outbox(uuid, metadata, payload, type, epoch, partition, partition_key, source, aggregate_id)
                values (?, '{}', '{"key": "value"}', 'some.event', 1, 0, 'key', ?, 'aggregate-1')
                """, uuid, source);
    }

    private void bindQueue(String source, Queue target) {
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        TopicExchange exchange = new TopicExchange("__MR__" + source, true, false);
        admin.declareExchange(exchange);
        admin.declareQueue(target);
        admin.declareBinding(BindingBuilder.bind(target).to(exchange).with("#"));
    }

    private void assertReceived(String queueName, String... uuids) {
        List<String> received = new ArrayList<>();
        await().atMost(TIMEOUT).untilAsserted(() -> {
            Message message;
            while ((message = rabbit.receive(queueName)) != null) {
                received.add(message.getMessageProperties().getMessageId());
            }
            assertThat(received).containsExactly(uuids);
        });
    }

    private void awaitOutbox(String... uuids) {
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(outbox()).containsExactlyInAnyOrder(uuids));
    }

    private void assertOutboxKeeps(String uuid) {
        await().during(Duration.ofSeconds(5)).atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(outbox()).containsExactly(uuid));
    }

    private List<String> outbox() {
        return jdbc.queryForList("select uuid from outbox_schema.outbox", String.class);
    }

    private boolean slotIsActive() {
        return !jdbc.queryForList("select 1 from pg_replication_slots where active").isEmpty();
    }

    private String health(String path) throws IOException, InterruptedException {
        URI uri = URI.create("http://localhost:" + relay.getEnvironment().getProperty("local.server.port") + "/actuator/health" + path);
        try (HttpClient client = HttpClient.newHttpClient()) {
            String body = client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString()).body();
            // The overall status comes last; component statuses come before it.
            return path.isEmpty() ? body.substring(body.lastIndexOf("\"status\"")) : body;
        }
    }

    private static DriverManagerDataSource dataSource(String database) {
        String url = "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(5432) + "/" + database;
        return new DriverManagerDataSource(url, POSTGRES.getUsername(), POSTGRES.getPassword());
    }
}
