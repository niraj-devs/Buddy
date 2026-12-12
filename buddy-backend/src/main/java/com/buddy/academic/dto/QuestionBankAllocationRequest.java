package com.buddy.academic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record QuestionBankAllocationRequest(
        @NotNull(message = "Section ID is required")
        @Positive(message = "Section ID must be positive")
        Long sectionId
) {
}