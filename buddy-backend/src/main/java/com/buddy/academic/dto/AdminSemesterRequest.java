package com.buddy.academic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AdminSemesterRequest(
    @NotNull @Positive Long branchId,
    @NotNull Short semesterNumber
) {}