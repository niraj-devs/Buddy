package com.buddy.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdminBranchRequest(
    @NotNull @Positive Long collegeId,
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Size(max = 20) String code
) {}