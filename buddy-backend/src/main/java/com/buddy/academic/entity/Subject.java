package com.buddy.academic.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(
    name = "subjects",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_subjects_semester_code",
            columnNames = {"semester_id", "code"}
        )
    },
    indexes = {
        @Index(
            name = "idx_subjects_regulation_type",
            columnList = "regulation, subject_type"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "semester_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_subjects_semester")
    )
    private Semester semester;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, precision = 3, scale = 1)
    private BigDecimal credits;

    @Column(length = 10)
    private String regulation;

    @Column(length = 30)
    private String category;

    @Column(name = "subject_type", length = 20)
    private String subjectType;

    @Column(name = "elective_group", length = 30)
    private String electiveGroup;

    @Column(name = "elective_alternative", length = 30)
    private String electiveAlternative;

    @Column(name = "verification_status", length = 30)
    private String verificationStatus;

    @Column(name = "source_filename", length = 255)
    private String sourceFilename;

    private Integer courseStructurePage;

    private Integer detailedSyllabusPage;

    @Column(name = "source_subject_code", length = 30)
    private String sourceSubjectCode;

    @Column(name = "code_generated", nullable = false)
    private boolean codeGenerated;
}
