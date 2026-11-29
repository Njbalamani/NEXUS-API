package com.nexusapi.config;

import com.nexusapi.platform.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(prefix = "nexus.infrastructure", name = "kafka", havingValue = "true")
public class KafkaTopicsConfig {
    @Bean
    public NewTopic apiRequestsTopic() {
        return TopicBuilder.name(Topics.API_REQUESTS).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic auditEventsTopic() {
        return TopicBuilder.name(Topics.AUDIT_EVENTS).partitions(3).replicas(1).build();
    }
}
