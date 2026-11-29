package com.nexusapi.persistence.entity;

import com.nexusapi.common.enums.BillingInterval;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "api_plans")
@Getter @Setter @NoArgsConstructor
public class ApiPlan {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "api_version_id", nullable = false)
    private ApiVersion apiVersion;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(length = 500)
    private String description;
    @Column(nullable = false)
    private int rateLimit = 60;
    @Column(nullable = false)
    private int quotaPerMonth = 10000;
    @Column(nullable = false)
    private long priceCents = 0;
    @Enumerated(EnumType.STRING) @Column(name = "billing_interval", nullable = false, length = 20)
    private BillingInterval interval = BillingInterval.MONTHLY;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
