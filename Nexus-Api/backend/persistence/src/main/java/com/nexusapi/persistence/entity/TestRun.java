package com.nexusapi.persistence.entity;

import com.nexusapi.common.enums.TestResult;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "test_runs")
@Getter @Setter @NoArgsConstructor
public class TestRun {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "api_version_id")
    private UUID apiVersionId;
    @Column(nullable = false, length = 16)
    private String method;
    @Column(nullable = false, length = 500)
    private String path;
    @Column(columnDefinition = "text")
    private String headersJson;
    @Column(columnDefinition = "text")
    private String requestBody;
    private Integer expectedStatus;
    @Column(length = 255)
    private String expectedBodyContains;
    private Integer actualStatus;
    @Column(columnDefinition = "text")
    private String responseBody;
    @Column(columnDefinition = "text")
    private String validationMessage;
    private long latencyMs;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private TestResult result = TestResult.ERROR;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
