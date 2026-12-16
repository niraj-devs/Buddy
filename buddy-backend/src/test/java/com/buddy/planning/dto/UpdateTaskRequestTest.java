package com.buddy.planning.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UpdateTaskRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void shouldAcceptAllSupportedStatuses() {
        for (String status : new String[]{
                "TODO", "IN_PROGRESS", "COMPLETED", "CANCELLED"
        }) {
            UpdateTaskRequest request =
                    new UpdateTaskRequest("Valid task", null, null, null, status);

            assertTrue(
                    validator.validate(request).isEmpty(),
                    "Expected status to be accepted: " + status
            );
        }
    }

    @Test
    void shouldRejectUnsupportedStatus() {
        UpdateTaskRequest request =
                new UpdateTaskRequest("Valid task", null, null, null, "INVALID");

        assertTrue(
                validator.validate(request).stream()
                        .anyMatch(error -> error.getPropertyPath().toString().equals("status"))
        );
    }

    @Test
    void shouldRejectBlankTitle() {
        UpdateTaskRequest request =
                new UpdateTaskRequest("   ", null, null, null, "TODO");

        assertTrue(
                validator.validate(request).stream()
                        .anyMatch(error -> error.getPropertyPath().toString().equals("title"))
        );
    }
}
