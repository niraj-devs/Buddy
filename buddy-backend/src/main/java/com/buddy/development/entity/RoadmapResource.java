package com.buddy.development.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "roadmap_resources",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_roadmap_resources_skill_order",
            columnNames = {"roadmap_skill_id", "sequence_order"}
        )
    },
    indexes = {
        @Index(
            name = "idx_roadmap_resources_skill",
            columnList = "roadmap_skill_id"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class RoadmapResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "roadmap_skill_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_roadmap_resources_roadmap_skill")
    )
    private RoadmapSkill roadmapSkill;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 1000)
    private String url;

    @Column(name = "resource_type", nullable = false, length = 30)
    private String resourceType;

    @Column(name = "sequence_order", nullable = false)
    private Integer sequenceOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
