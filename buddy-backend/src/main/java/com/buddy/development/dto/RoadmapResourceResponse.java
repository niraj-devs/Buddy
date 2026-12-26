package com.buddy.development.dto;

public record RoadmapResourceResponse(
        Long id,
        String title,
        String url,
        String resourceType,
        Integer sequenceOrder
) {
}
