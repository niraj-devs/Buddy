package com.buddy.development.controller;

import com.buddy.development.dto.*;
import com.buddy.development.service.StudentSkillService;
import com.buddy.development.service.SkillUnlockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentSkillControllerTest {

    @Mock StudentSkillService studentSkillService;
    @Mock SkillUnlockService skillUnlockService;
    @Mock Authentication authentication;

    @InjectMocks StudentSkillController controller;

    @Test
    void getUnlockStatusDelegatesUsingAuthenticatedEmail() {
        when(authentication.getName()).thenReturn("student@example.com");
        SkillUnlockResponse expected =
                new SkillUnlockResponse(1L, "Java", true, Collections.emptyList());
        when(skillUnlockService.getSkillUnlockStatus("student@example.com", 1L))
                .thenReturn(expected);

        assertSame(expected, controller.getUnlockStatus(1L, authentication));
        verify(skillUnlockService).getSkillUnlockStatus("student@example.com", 1L);
    }

    @Test
    void getMySkillsDelegatesUsingAuthenticatedEmail() {
        when(authentication.getName()).thenReturn("student@example.com");
        when(studentSkillService.getMySkills("student@example.com"))
                .thenReturn(Collections.emptyList());

        assertTrue(controller.getMySkills(authentication).isEmpty());
        verify(studentSkillService).getMySkills("student@example.com");
    }

    @Test
    void updateProgressPassesRequestedPercentageToService() {
        when(authentication.getName()).thenReturn("student@example.com");
        UpdateSkillProgressRequest request =
                new UpdateSkillProgressRequest(new BigDecimal("80"));

        StudentSkillResponse expected = new StudentSkillResponse(
                1L, "Java", "Programming", "IN_PROGRESS",
                new BigDecimal("80"), null, null, null
        );

        when(studentSkillService.updateProgress(
                "student@example.com", 1L, new BigDecimal("80")))
                .thenReturn(expected);

        assertSame(expected, controller.updateProgress(1L, request, authentication));
        verify(studentSkillService).updateProgress(
                "student@example.com", 1L, new BigDecimal("80"));
    }

    @Test
    void getRoadmapProgressDelegatesToService() {
        when(authentication.getName()).thenReturn("student@example.com");
        RoadmapProgressResponse expected = new RoadmapProgressResponse(
                1L, "Java Backend", 5, 1,
                new BigDecimal("20"), Collections.emptyList()
        );

        when(studentSkillService.getRoadmapProgress("student@example.com", 1L))
                .thenReturn(expected);

        assertSame(expected, controller.getRoadmapProgress(1L, authentication));
        verify(studentSkillService).getRoadmapProgress("student@example.com", 1L);
    }
}