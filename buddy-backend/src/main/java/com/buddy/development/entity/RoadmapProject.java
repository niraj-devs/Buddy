package com.buddy.development.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "roadmap_projects",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_roadmap_projects_roadmap_order",
            columnNames = {"roadmap_id", "sequence_order"}
        )
    },
    indexes = {
        @Index(
            name = "idx_roadmap_projects_roadmap_stage",
            columnList = "roadmap_id, stage"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class RoadmapProject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "roadmap_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_roadmap_projects_roadmap")
    )
    private Roadmap roadmap;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoadmapStage stage;

    @Column(name = "sequence_order", nullable = false)
    private Integer sequenceOrder;

    @Column(name = "expected_outcome", columnDefinition = "TEXT")
    private String expectedOutcome;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
