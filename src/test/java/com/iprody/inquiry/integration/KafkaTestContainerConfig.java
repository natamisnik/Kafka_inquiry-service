package com.iprody.inquiry.integration;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Testcontainers
@SpringBootTest
public abstract class KafkaTestContainerConfig {

    public static final int PARTITION_COUNT = 1;
    public static final int TIMEOUT = 30;

    @Container
    protected static final KafkaContainer KAFKA_CONTAINER =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.9.4"))
                    .waitingFor(Wait.forLogMessage(".*started.*", 1));

    static {
        KAFKA_CONTAINER.start();
    }

    @DynamicPropertySource
    static void kafkaProperties(final DynamicPropertyRegistry registry) {

        registry.add("spring.kafka.bootstrap-servers",
                KAFKA_CONTAINER::getBootstrapServers);
    }

    @BeforeAll
    static void setupKafkaTopics() {

        await().atMost(TIMEOUT, TimeUnit.SECONDS)
                .pollInterval(Duration.ofSeconds(1))
                .until(() -> {
                    try {
                        return KAFKA_CONTAINER.isRunning();
                    } catch (Exception e) {
                        return false;
                    }
                });

        createTopic("saga.payment.completed");
        createTopic("saga.payment.failed");
        createTopic("saga.arrangement.completed");
        createTopic("saga.arrangement.failed");
        createTopic("test.saga.inquiry.started");
        createTopic("test.saga.compensate");
        createTopic("test.inquiry.paid");
    }

    private static void createTopic(final String topic) {
        Map<String, Object> props = new HashMap<>();
        props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA_CONTAINER.getBootstrapServers());

        try (AdminClient admin = AdminClient.create(props)) {
            NewTopic newTopic = new NewTopic(
                    topic,
                    PARTITION_COUNT,
                    (short) 1
            );
            admin.createTopics(List.of(newTopic)).all().get();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
