package com.nexusapi.common;

public interface EventPublisher {
    void publishApiEvent(ApiEvent event);
    void publishAuditEvent(AuditEvent event);
}
