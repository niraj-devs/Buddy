package com.buddy.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminCollegeRequest(
    @NotBlank @Size(max = 200) String name,
    @Size(max = 100) String city,
    @Size(max = 100) String state
) {}