package com.nexusapi.persistence.entity;

import com.nexusapi.common.enums.ApiKeyStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "api_keys")
@Getter @Setter @NoArgsConstructor
public class ApiKey {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "subscription_id")
    private Subscription subscription;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 40)
    private String keyPrefix;
    @Column(nullable = false, unique = true, length = 128)
    private String keyHash;
    @Column(nullable = false, length = 8)
    private String lastFour;
    @Column(length = 128)
    private String signingSecretHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ApiKeyStatus status = ApiKeyStatus.ACTIVE;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant createdAt;
    private Instant expiresAt;
    private Instant lastUsedAt;
    private Instant revokedAt;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "rotated_from")
    private ApiKey rotatedFrom;
}
