package com.buddy.planning.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.planning.dto.CreateMilestoneRequest;
import com.buddy.planning.dto.UpdateMilestoneRequest;
import com.buddy.planning.entity.Goal;
import com.buddy.planning.entity.Milestone;
import com.buddy.planning.repository.GoalRepository;
import com.buddy.planning.repository.MilestoneRepository;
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
class MilestoneServiceTest {

    @Mock
    private MilestoneRepository milestoneRepository;

    @Mock
    private GoalRepository goalRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private PlanningProgressService planningProgressService;

    @InjectMocks
    private MilestoneService milestoneService;

    private User user;
    private Student student;
    private Goal goal;
    private Milestone milestone;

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

        milestone = new Milestone();
        milestone.setId(200L);
        milestone.setGoal(goal);
        milestone.setTitle("Complete REST APIs");
        milestone.setDescription("Build CRUD endpoints");
        milestone.setSequenceNumber(1);
        milestone.setTargetDate(LocalDate.now().plusDays(15));
        milestone.setStatus("NOT_STARTED");

        lenient().when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(user));
        lenient().when(studentRepository.findByUserId(1L))
                .thenReturn(Optional.of(student));
    }

    @Test
    void createMilestoneShouldSaveAndRecalculateGoal() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.of(goal));
        when(milestoneRepository.existsByGoalIdAndSequenceNumber(100L, 1))
                .thenReturn(false);
        when(milestoneRepository.save(any(Milestone.class)))
                .thenAnswer(invocation -> {
                    Milestone saved = invocation.getArgument(0);
                    saved.setId(200L);
                    return saved;
                });

        var response = milestoneService.createMilestone(
                "student@example.com",
                100L,
                new CreateMilestoneRequest(
                        "  Complete REST APIs  ",
                        "Build CRUD endpoints",
                        1,
                        LocalDate.now().plusDays(15)
                )
        );

        assertEquals(200L, response.id());
        assertEquals(100L, response.goalId());
        assertEquals("Complete REST APIs", response.title());
        assertEquals(1, response.sequenceNumber());
        assertEquals("NOT_STARTED", response.status());

        verify(planningProgressService).recalculateGoal(100L);
    }

    @Test
    void createMilestoneShouldRejectDuplicateSequenceNumber() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.of(goal));
        when(milestoneRepository.existsByGoalIdAndSequenceNumber(100L, 1))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> milestoneService.createMilestone(
                        "student@example.com",
                        100L,
                        new CreateMilestoneRequest("Milestone", null, 1, null)
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(milestoneRepository, never()).save(any());
        verify(planningProgressService, never()).recalculateGoal(any());
    }

    @Test
    void createMilestoneShouldRejectUnownedGoal() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> milestoneService.createMilestone(
                        "student@example.com",
                        100L,
                        new CreateMilestoneRequest("Milestone", null, 1, null)
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getMilestonesShouldReturnGoalMilestones() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(100L))
                .thenReturn(List.of(milestone));

        var responses = milestoneService.getMilestones(
                "student@example.com", 100L
        );

        assertEquals(1, responses.size());
        assertEquals("Complete REST APIs", responses.get(0).title());
        verify(milestoneRepository)
                .findByGoalIdOrderBySequenceNumber(100L);
    }

    @Test
    void getMilestonesShouldRejectUnownedGoal() {
        when(goalRepository.findByIdAndStudentId(100L, 10L))
                .thenReturn(Optional.empty());

        assertEquals(
                HttpStatus.NOT_FOUND,
                assertThrows(
                        ResponseStatusException.class,
                        () -> milestoneService.getMilestones(
                                "student@example.com", 100L
                        )
                ).getStatusCode()
        );

        verify(milestoneRepository, never())
                .findByGoalIdOrderBySequenceNumber(any());
    }

    @Test
    void getMilestoneShouldReturnOwnedMilestone() {
        when(milestoneRepository.findByIdAndGoalStudentId(200L, 10L))
                .thenReturn(Optional.of(milestone));

        var response = milestoneService.getMilestone(
                "student@example.com", 200L
        );

        assertEquals(200L, response.id());
        assertEquals(100L, response.goalId());
        assertEquals("Complete REST APIs", response.title());
    }

    @Test
    void getMilestoneShouldRejectUnownedMilestone() {
        when(milestoneRepository.findByIdAndGoalStudentId(999L, 10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> milestoneService.getMilestone(
                        "student@example.com", 999L
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updateMilestoneShouldUpdateFieldsAndRecalculateProgress() {
        when(milestoneRepository.findByIdAndGoalStudentId(200L, 10L))
                .thenReturn(Optional.of(milestone));
        when(milestoneRepository.save(any(Milestone.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = milestoneService.updateMilestone(
                "student@example.com",
                200L,
                new UpdateMilestoneRequest(
                        "  Updated milestone  ",
                        "Updated description",
                        2,
                        LocalDate.now().plusDays(30)
                )
        );

        assertEquals("Updated milestone", response.title());
        assertEquals("Updated description", response.description());
        assertEquals(2, response.sequenceNumber());
        assertEquals(LocalDate.now().plusDays(30), response.targetDate());

        verify(milestoneRepository)
                .existsByGoalIdAndSequenceNumber(100L, 2);
        verify(planningProgressService).recalculateMilestone(200L);
    }

    @Test
    void updateMilestoneShouldRejectBlankTitle() {
        when(milestoneRepository.findByIdAndGoalStudentId(200L, 10L))
                .thenReturn(Optional.of(milestone));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> milestoneService.updateMilestone(
                        "student@example.com",
                        200L,
                        new UpdateMilestoneRequest("   ", null, null, null)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(milestoneRepository, never()).save(any());
        verify(planningProgressService, never()).recalculateMilestone(any());
    }

    @Test
    void updateMilestoneShouldRejectDuplicateSequenceNumber() {
        when(milestoneRepository.findByIdAndGoalStudentId(200L, 10L))
                .thenReturn(Optional.of(milestone));
        when(milestoneRepository.existsByGoalIdAndSequenceNumber(100L, 2))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> milestoneService.updateMilestone(
                        "student@example.com",
                        200L,
                        new UpdateMilestoneRequest(null, null, 2, null)
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(milestoneRepository, never()).save(any());
        verify(planningProgressService, never()).recalculateMilestone(any());
    }

    @Test
    void deleteMilestoneShouldDeleteAndRecalculateGoal() {
        when(milestoneRepository.findByIdAndGoalStudentId(200L, 10L))
                .thenReturn(Optional.of(milestone));

        milestoneService.deleteMilestone("student@example.com", 200L);

        verify(milestoneRepository).delete(milestone);
        verify(planningProgressService).recalculateGoal(100L);
    }
}