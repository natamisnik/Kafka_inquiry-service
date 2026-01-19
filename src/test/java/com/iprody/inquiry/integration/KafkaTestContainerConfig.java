package com.iprody.inquiry.integration;

import org.junit.jupiter.api.BeforeAll;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
public class KafkaTestContainerConfig {

    private static final int KAFKA_PORT = 9092;
    private static final int KAFKA_PORT_INTERNAL = 9093;
    public static final int PARTITION_COUNT = 1;

    @Container
    protected static final KafkaContainer KAFKA_CONTAINER =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.9.4"))
                    .withExposedPorts(KAFKA_PORT, KAFKA_PORT_INTERNAL)
                    .waitingFor(Wait.forLogMessage(".*started.*", 1));

    @DynamicPropertySource
    static void kafkaProperties(final DynamicPropertyRegistry registry) {

        registry.add("spring.kafka.bootstrap-servers",
                KAFKA_CONTAINER::getBootstrapServers);
        registry.add("spring.kafka.topics.payment-to-inquiry-topic",
                () -> "test.payment.status.update");
        registry.add("spring.kafka.topics.inquiry-to-arrangement-topic",
                () -> "test.inquiry.paid");
    }

    @BeforeAll
    static void setupKafkaTopics() {
        createTopic("test.payment.status.update");
        createTopic("test.inquiry.paid");
    }

    private static void createTopic(final String topic) {
        try {
            KAFKA_CONTAINER.execInContainer(
                    "kafka-topics",
                    "--create",
                    "--topic", topic,
                    "--partitions", String.valueOf(KafkaTestContainerConfig.PARTITION_COUNT),
                    "--replication-factor", "1",
                    "--bootstrap-server", "localhost:9092"
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to create topic: " + "test.payment.status.update", e);
        }
    }
}
