package com.nexusapi.persistence.entity;

import com.nexusapi.common.enums.ApiLifecycle;
import com.nexusapi.common.enums.Visibility;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "apis")
@Getter @Setter @NoArgsConstructor
public class ApiDefinition {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "provider_organization_id", nullable = false)
    private Organization providerOrganization;
    @Column(nullable = false, unique = true, length = 120)
    private String slug;
    @Column(nullable = false, length = 160)
    private String name;
    @Column(length = 100)
    private String category;
    @Column(columnDefinition = "text")
    private String description;
    @Column(columnDefinition = "text")
    private String documentation;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Visibility visibility = Visibility.PUBLIC;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ApiLifecycle status = ApiLifecycle.DRAFT;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @UpdateTimestamp @Column(nullable = false)
    private Instant updatedAt;
}
