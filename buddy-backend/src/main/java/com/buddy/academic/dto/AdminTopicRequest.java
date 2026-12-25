package com.buddy.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdminTopicRequest(
    @NotNull @Positive Long unitId,
    @NotBlank @Size(max = 5000) String title,
    String description,
    @NotNull Short sequenceNumber
) {}
