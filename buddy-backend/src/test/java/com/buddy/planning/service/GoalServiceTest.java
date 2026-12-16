package com.buddy.planning.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.planning.dto.CreateGoalRequest;
import com.buddy.planning.dto.UpdateGoalRequest;
import com.buddy.planning.entity.Goal;
import com.buddy.planning.repository.GoalRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    @Mock
    private GoalRepository goalRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private PlanningProgressService planningProgressService;

    @InjectMocks
    private GoalService goalService;

    private User user;
    private Student student;
    private Goal goal;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setEmail("student@example.com");

        student = new Student();
        student.setId(10L);
        student.setUser(user);

        goal = new Goal();
        goal.setId(100L);
        goal.setStudent(student);
        goal.setTitle("Learn Spring Boot");
        goal.setDescription("Complete backend learning");
        goal.setGoalType("CAREER");
        goal.setTargetDate(LocalDate.now().plusDays(30));
        goal.setStatus("NOT_STARTED");

        lenient().when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(user));
        lenient().when(studentRepository.findByUserId(1L))
                .thenReturn(Optional.of(student));
    }

    @Test
    void createGoalShouldSaveGoalWithNormalizedType() {
        when(goalRepository.save(any(Goal.class))).thenAnswer(invocation -> {
            Goal saved = invocation.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        var response = goalService.createGoal(
                "student@example.com",
                new CreateGoalRequest(
                        "  Learn Spring Boot  ",
                        "Backend learning",
                        " career ",
                        LocalDate.now().plusDays(30)
                )
        );

        assertEquals(100L, response.id());
        assertEquals("Learn Spring Boot", response.title());
        assertEquals("CAREER", response.goalType());
        assertEquals("NOT_STARTED", response.status());
        verify(goalRepository).save(any(Goal.class));
    }

    @Test
    void createGoalShouldRejectInvalidType() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> goalService.createGoal(
                        "student@example.com",
                        new CreateGoalRequest(
                                "Goal",
                                null,
                                "INVALID",
                                null
                        )
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(goalRepository, never()).save(any());
    }

    @Test
    void getMyGoalsShouldReturnStudentGoals() {
        when(goalRepository.findByStudentId(10L))
                .thenReturn(List.of(goal));

        var responses = goalService.getMyGoals("student@example.com");

        assertEquals(1, responses.size());
        assertEquals("Learn Spring Boot", responses.get(0).title());
        verify(goalRepository).findByStudentId(10L);
    }

    @Test
    void getGoalShouldReturnOwnedGoal() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.of(goal));

        var response = goalService.getGoal("student@example.com", 100L);

        assertEquals(100L, response.id());
        assertEquals("CAREER", response.goalType());
    }

    @Test
    void getGoalShouldRejectGoalNotOwnedByStudent() {
        when(goalRepository.findByIdAndStudentId(999L, 10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> goalService.getGoal("student@example.com", 999L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updateGoalShouldUpdateFieldsAndRecalculateProgress() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.of(goal));
        when(goalRepository.save(any(Goal.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = goalService.updateGoal(
                "student@example.com",
                100L,
                new UpdateGoalRequest(
                        "  Updated Goal  ",
                        "Updated description",
                        " skill ",
                        LocalDate.now().plusDays(60)
                )
        );

        assertEquals("Updated Goal", response.title());
        assertEquals("Updated description", response.description());
        assertEquals("SKILL", response.goalType());
        assertEquals(LocalDate.now().plusDays(60), response.targetDate());

        verify(planningProgressService).recalculateGoal(100L);
    }

    @Test
    void updateGoalShouldRejectBlankTitle() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.of(goal));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> goalService.updateGoal(
                        "student@example.com",
                        100L,
                        new UpdateGoalRequest("   ", null, null, null)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(goalRepository, never()).save(any());
        verify(planningProgressService, never()).recalculateGoal(any());
    }

    @Test
    void updateGoalShouldRejectInvalidType() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.of(goal));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> goalService.updateGoal(
                        "student@example.com",
                        100L,
                        new UpdateGoalRequest(null, null, "INVALID", null)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(goalRepository, never()).save(any());
        verify(planningProgressService, never()).recalculateGoal(any());
    }

    @Test
    void deleteGoalShouldDeleteOwnedGoal() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.of(goal));

        goalService.deleteGoal("student@example.com", 100L);

        verify(goalRepository).delete(goal);
    }

    @Test
    void shouldRejectWhenAuthenticatedUserDoesNotExist() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> goalService.getMyGoals("missing@example.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldRejectWhenStudentProfileDoesNotExist() {
        lenient().when(studentRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> goalService.getMyGoals("student@example.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}