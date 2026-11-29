package com.nexusapi.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "teams")
@Getter @Setter @NoArgsConstructor
public class Team {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(length = 500)
    private String description;
    @CreationTimestamp @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Team(Organization organization, String name, String description) {
        this.organization = organization;
        this.name = name;
        this.description = description;
    }
}
