package com.nexusapi.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "api_request_logs")
@Getter @Setter @NoArgsConstructor
public class ApiRequestLog {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "organization_id")
    private UUID organizationId;
    @Column(name = "api_id")
    private UUID apiId;
    @Column(name = "api_version_id")
    private UUID apiVersionId;
    @Column(name = "subscription_id")
    private UUID subscriptionId;
    @Column(name = "api_key_id")
    private UUID apiKeyId;
    @Column(nullable = false, length = 16)
    private String method;
    @Column(nullable = false, length = 500)
    private String path;
    @Column(nullable = false)
    private int statusCode;
    @Column(nullable = false)
    private long latencyMs;
    @Column(nullable = false)
    private boolean success;
    @Column(length = 500)
    private String errorMessage;
    @Column(length = 80)
    private String clientIp;
    @Column(length = 255)
    private String userAgent;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant timestamp;
}
