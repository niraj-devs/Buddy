package com.buddy.development.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponse(
        Long id,
        String title,
        String description,
        String repositoryUrl,
        String liveDemoUrl,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        List<ProjectSkillResponse> skills,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}