package com.nexusapi.platform.audit;

import com.nexusapi.common.AuditEvent;
import com.nexusapi.common.AuthenticatedUser;
import com.nexusapi.common.EventPublisher;
import com.nexusapi.persistence.entity.AuditLog;
import com.nexusapi.persistence.repository.AuditLogRepository;
import com.nexusapi.platform.config.CurrentUser;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditLogRepository repository;
    private final EventPublisher eventPublisher;
    private final CurrentUser currentUser;

    public AuditService(AuditLogRepository repository, EventPublisher eventPublisher, CurrentUser currentUser) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.currentUser = currentUser;
    }

    public void log(String action, String resourceType, String resourceId, String details) {
        Optional<AuthenticatedUser> user = currentUser.get();
        AuditEvent event = new AuditEvent(UUID.randomUUID(), Instant.now(),
                user.map(AuthenticatedUser::userId).orElse(null),
                user.map(AuthenticatedUser::email).orElse("system"),
                action, resourceType, resourceId, details);
        persist(event);
        eventPublisher.publishAuditEvent(event);
    }

    public void persist(AuditEvent event) {
        AuditLog log = new AuditLog();
        log.setActorId(event.actorId());
        log.setActorEmail(event.actorEmail());
        log.setAction(event.action());
        log.setResourceType(event.resourceType());
        log.setResourceId(event.resourceId());
        log.setDetails(event.details());
        repository.save(log);
    }
}
