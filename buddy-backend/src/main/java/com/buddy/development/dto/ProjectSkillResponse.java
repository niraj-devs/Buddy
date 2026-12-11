package com.buddy.development.dto;

public record ProjectSkillResponse(
        Long skillId,
        String skillName,
        Long evidenceId,
        String verificationStatus
) {
}