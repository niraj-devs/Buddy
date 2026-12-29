package com.buddy.opportunity.dto;

public record OpportunityRequiredSkill(
        Long opportunityId,
        Long skillId,
        String skillName
) {
}
