package com.buddy.academic.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "question_bank_allocations",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_question_bank_file_section",
            columnNames = {"file_id", "section_id"}
        )
    },
    indexes = {
        @Index(
            name = "idx_question_bank_allocations_section",
            columnList = "section_id"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class QuestionBankAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "file_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_question_bank_allocation_file")
    )
    private QuestionBankFile file;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "section_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_question_bank_allocation_section")
    )
    private Section section;

    @Column(name = "allocated_at", nullable = false, updatable = false)
    private LocalDateTime allocatedAt;

    @PrePersist
    protected void onCreate() {
        allocatedAt = LocalDateTime.now();
    }
}