package com.nexusapi.persistence.entity;

import com.nexusapi.common.enums.ApiLifecycle;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "api_versions", uniqueConstraints = @UniqueConstraint(columnNames = {"api_id", "version"}))
@Getter @Setter @NoArgsConstructor
public class ApiVersion {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "api_id", nullable = false)
    private ApiDefinition api;
    @Column(nullable = false, length = 30)
    private String version;
    @Column(nullable = false, length = 180)
    private String basePath = "/v1";
    @Lob @Column(columnDefinition = "text")
    private String openApiSpec;
    @Column(length = 500)
    private String changelog;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ApiLifecycle status = ApiLifecycle.DRAFT;
    private Instant publishedAt;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
