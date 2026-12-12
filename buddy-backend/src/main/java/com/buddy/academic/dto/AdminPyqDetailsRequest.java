package com.buddy.academic.dto;

import jakarta.validation.constraints.*;
import jakarta.validation.constraints.Size;

public record AdminPyqDetailsRequest(
    @NotNull @Min(1900) Short examYear,
    @Size(max = 50) String examSession,
    @Size(max = 200) String university,
    @Size(max = 50) String paperCode
) {}