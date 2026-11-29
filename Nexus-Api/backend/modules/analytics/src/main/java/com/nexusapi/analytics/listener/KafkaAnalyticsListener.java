package com.nexusapi.analytics.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusapi.analytics.service.AnalyticsService;
import com.nexusapi.common.ApiEvent;
import com.nexusapi.platform.events.Topics;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "nexus.infrastructure", name = "kafka", havingValue = "true")
public class KafkaAnalyticsListener {
    private final AnalyticsService service;
    private final ObjectMapper objectMapper;

    public KafkaAnalyticsListener(AnalyticsService service, ObjectMapper objectMapper) {
        this.service = service;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = Topics.API_REQUESTS, groupId = "nexus-analytics")
    public void on(String payload) {
        try {
            service.persist(objectMapper.readValue(payload, ApiEvent.class));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to consume API event", e);
        }
    }
}
