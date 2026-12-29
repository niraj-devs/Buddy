package com.buddy.opportunity.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OpportunityRecommendationCandidate(
        Long id,
        String title,
        BigDecimal minCgpa,
        Short targetGradYear,
        LocalDateTime deadline
) {
}
