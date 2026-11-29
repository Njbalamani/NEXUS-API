package com.nexusapi.platform.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusapi.common.ApiEvent;
import com.nexusapi.common.AuditEvent;
import com.nexusapi.common.EventPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaEventPublisher implements EventPublisher {
    private final ApplicationEventPublisher localPublisher;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final boolean kafkaEnabled;

    public KafkaEventPublisher(ApplicationEventPublisher localPublisher, ObjectMapper objectMapper,
                               KafkaTemplate<String, String> kafkaTemplate,
                               @Value("${nexus.infrastructure.kafka:false}") boolean kafkaEnabled) {
        this.localPublisher = localPublisher;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaEnabled = kafkaEnabled;
    }

    @Override
    public void publishApiEvent(ApiEvent event) {
        localPublisher.publishEvent(event);
        if (kafkaEnabled) send(Topics.API_REQUESTS, event.eventId().toString(), event);
    }

    @Override
    public void publishAuditEvent(AuditEvent event) {
        localPublisher.publishEvent(event);
        if (kafkaEnabled) send(Topics.AUDIT_EVENTS, event.eventId().toString(), event);
    }

    private void send(String topic, String key, Object event) {
        try {
            kafkaTemplate.send(topic, key, objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to serialize event", e);
        }
    }
}
