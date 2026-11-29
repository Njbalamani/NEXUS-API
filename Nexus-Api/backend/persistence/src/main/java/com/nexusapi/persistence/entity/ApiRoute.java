package com.nexusapi.persistence.entity;

import com.nexusapi.common.enums.AuthType;
import com.nexusapi.common.enums.RouteStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "api_routes")
@Getter @Setter @NoArgsConstructor
public class ApiRoute {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "api_version_id", nullable = false)
    private ApiVersion apiVersion;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 255)
    private String path;
    @Column(nullable = false, length = 120)
    private String methods = "GET,POST,PUT,PATCH,DELETE";
    @Column(nullable = false, length = 500)
    private String targetUrl;
    @Column(length = 500)
    private String canaryUrl;
    @Column(nullable = false)
    private int canaryWeight = 0;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private AuthType authType = AuthType.API_KEY;
    @Column(nullable = false)
    private int rateLimit = 60;
    @Column(length = 255)
    private String requiredQueryParams;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private RouteStatus status = RouteStatus.ACTIVE;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @UpdateTimestamp @Column(nullable = false)
    private Instant updatedAt;
}
