package com.buddy.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdminResourceRequest(
    @NotNull @Positive Long topicId,
    @NotBlank @Size(max = 30) String resourceType,
    @NotBlank @Size(max = 200) String title,
    @NotBlank @Size(max = 1000) String url,
    String description
) {}