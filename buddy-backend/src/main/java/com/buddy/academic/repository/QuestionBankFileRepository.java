package com.buddy.academic.repository;

import com.buddy.academic.entity.QuestionBankFile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionBankFileRepository
        extends JpaRepository<QuestionBankFile, Long> {
}