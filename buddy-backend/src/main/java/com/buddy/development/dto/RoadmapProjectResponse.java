package com.buddy.development.dto;

public record RoadmapProjectResponse(
        Long id,
        String title,
        String description,
        String stage,
        Integer sequenceOrder,
        String expectedOutcome
) {
}
