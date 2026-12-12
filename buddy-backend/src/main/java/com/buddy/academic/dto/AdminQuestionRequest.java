package com.buddy.academic.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record AdminQuestionRequest(
    @NotNull @Positive Long topicId,
    @NotBlank String questionText,
    @NotBlank @Pattern(regexp = "MCQ|SHORT_ANSWER|LONG_ANSWER|CODING|DESCRIPTIVE") String questionType,
    @NotBlank @Pattern(regexp = "EASY|MEDIUM|HARD") String difficulty,
    @NotNull @DecimalMin("0.01") @Digits(integer = 3, fraction = 2) BigDecimal marks,
    @NotBlank @Pattern(regexp = "QUESTION_BANK|PYQ") String sourceType,
    String answer,
    String explanation
) {}