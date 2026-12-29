package com.buddy.opportunity.dto;

import java.time.LocalDateTime;

public record OpportunitySummaryResponse(
        Long id,
        String title,
        String organization,
        String opportunityType,
        String location,
        String workMode,
        LocalDateTime deadline,
        String source
) {
}
