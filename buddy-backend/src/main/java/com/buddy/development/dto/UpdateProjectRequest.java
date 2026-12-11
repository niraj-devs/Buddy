package com.buddy.development.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record UpdateProjectRequest(

        @NotBlank(message = "Project title is required")
        @Size(max = 200)
        String title,

        String description,

        @Size(max = 1000)
        String repositoryUrl,

        @Size(max = 1000)
        String liveDemoUrl,

        LocalDate startDate,

        LocalDate endDate,

        @Pattern(
                regexp = "IN_PROGRESS|COMPLETED|ON_HOLD",
                message = "Invalid project status"
        )
        String status,

        List<Long> skillIds
) {
}