package com.buddy.academic.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "lab_experiments",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_lab_experiments_subject_number",
            columnNames = {"subject_id", "experiment_number"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class LabExperiment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "subject_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_lab_experiments_subject")
    )
    private Subject subject;

    @Column(name = "experiment_number", nullable = false)
    private Short experimentNumber;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String title;
}
