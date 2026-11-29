package com.nexusapi.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "oauth_clients")
@Getter @Setter @NoArgsConstructor
public class OAuthClient {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;
    @Column(nullable = false, unique = true, length = 80)
    private String clientId;
    @Column(nullable = false, length = 255)
    private String clientSecretHash;
    @Column(nullable = false, length = 255)
    private String scopes = "api:read,api:write";
    @Column(nullable = false)
    private boolean enabled = true;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
