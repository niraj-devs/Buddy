package com.buddy.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AdminSubjectRequest(
    @NotNull @Positive Long semesterId,
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Size(max = 30) String code,
    @NotNull @DecimalMin("0.0") BigDecimal credits
) {}