package com.buddy.academic.repository;

import com.buddy.academic.entity.QuestionBankAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuestionBankAllocationRepository
        extends JpaRepository<QuestionBankAllocation, Long> {

    List<QuestionBankAllocation> findBySectionIdOrderByAllocatedAtDesc(
        Long sectionId
    );

    List<QuestionBankAllocation> findByFileId(Long fileId);

    Optional<QuestionBankAllocation> findByFileIdAndSectionId(
        Long fileId,
        Long sectionId
    );
}