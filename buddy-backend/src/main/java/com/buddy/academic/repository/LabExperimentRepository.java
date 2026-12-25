package com.buddy.academic.repository;

import com.buddy.academic.entity.LabExperiment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabExperimentRepository
        extends JpaRepository<LabExperiment, Long> {

    List<LabExperiment> findBySubjectIdOrderByExperimentNumber(Long subjectId);

    boolean existsBySubjectIdAndExperimentNumber(
        Long subjectId,
        Short experimentNumber
    );

    long countBySubjectId(Long subjectId);
}
