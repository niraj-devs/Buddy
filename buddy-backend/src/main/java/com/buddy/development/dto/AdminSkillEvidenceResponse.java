package com.buddy.development.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AdminSkillEvidenceResponse(
        Long id,
        Long studentId,
        String studentName,
        String studentEmail,
        String rollNumber,
        Long skillId,
        String skillName,
        String evidenceType,
        String title,
        String description,
        String referenceUrl,
        LocalDate evidenceDate,
        String verificationStatus,
        LocalDateTime createdAt,
        Long reviewedByUserId,
        LocalDateTime reviewedAt,
        String reviewNote
) {
}