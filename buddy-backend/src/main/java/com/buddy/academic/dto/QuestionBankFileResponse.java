package com.buddy.academic.dto;

import java.time.LocalDateTime;
import java.util.List;

public record QuestionBankFileResponse(
        Long id,
        String originalFilename,
        String contentType,
        Long fileSize,
        LocalDateTime uploadedAt,
        List<QuestionBankSectionResponse> allocatedSections
) {
}