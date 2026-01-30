package com.iprody.inquiry.config;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class KafkaHealthIndicator implements HealthIndicator {

    private final AdminClient adminClient;

    public KafkaHealthIndicator(final KafkaProperties kafkaProperties) {
        this.adminClient = AdminClient.create(
                Map.of(
                        AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                        String.join(",", kafkaProperties.getBootstrapServers())
                )
        );
    }

    @Override
    public Health health() {
        try {
            adminClient.describeCluster().clusterId().get();
            return Health.up().withDetail("kafka", "available").build();
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
