package com.nexusapi.persistence.entity;

import com.nexusapi.common.enums.SubscriptionStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "subscriptions")
@Getter @Setter @NoArgsConstructor
public class Subscription {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "api_version_id", nullable = false)
    private ApiVersion apiVersion;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "plan_id", nullable = false)
    private ApiPlan plan;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private SubscriptionStatus status = SubscriptionStatus.PENDING;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "approved_by")
    private UserAccount approvedBy;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant requestedAt;
    private Instant approvedAt;
    private Instant expiresAt;
    private Instant cancelledAt;
    @Column(length = 500)
    private String rejectionReason;
}
