package com.nexusapi.analytics.listener;

import com.nexusapi.analytics.service.AnalyticsService;
import com.nexusapi.common.ApiEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "nexus.infrastructure", name = "kafka", havingValue = "false", matchIfMissing = true)
public class LocalAnalyticsListener {
    private final AnalyticsService service;

    public LocalAnalyticsListener(AnalyticsService service) {
        this.service = service;
    }

    @EventListener
    public void on(ApiEvent event) {
        service.persist(event);
    }
}
