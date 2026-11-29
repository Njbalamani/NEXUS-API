package com.nexusapi.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "audit_logs")
@Getter @Setter @NoArgsConstructor
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "actor_id")
    private UUID actorId;
    @Column(length = 190)
    private String actorEmail;
    @Column(nullable = false, length = 120)
    private String action;
    @Column(nullable = false, length = 80)
    private String resourceType;
    @Column(length = 80)
    private String resourceId;
    @Column(columnDefinition = "text")
    private String details;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant timestamp;
}
