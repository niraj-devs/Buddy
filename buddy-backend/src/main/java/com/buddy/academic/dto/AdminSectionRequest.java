package com.buddy.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdminSectionRequest(
    @NotNull @Positive Long semesterId,
    @NotBlank @Size(max = 50) String name
) {}