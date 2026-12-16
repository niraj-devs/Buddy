package com.buddy.planning.service;

import com.buddy.planning.entity.Goal;
import com.buddy.planning.entity.Milestone;
import com.buddy.planning.entity.Task;
import com.buddy.planning.repository.GoalRepository;
import com.buddy.planning.repository.MilestoneRepository;
import com.buddy.planning.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlanningProgressServiceTest {

    @Mock
    private GoalRepository goalRepository;

    @Mock
    private MilestoneRepository milestoneRepository;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private PlanningProgressService planningProgressService;

    private Goal createGoal(Long id, String status) {
        Goal goal = new Goal();
        goal.setId(id);
        goal.setStatus(status);
        return goal;
    }

    private Milestone createMilestone(Long id, Goal goal, String status) {
        Milestone milestone = new Milestone();
        milestone.setId(id);
        milestone.setGoal(goal);
        milestone.setStatus(status);
        return milestone;
    }

    private Task createTask(String status) {
        Task task = new Task();
        task.setStatus(status);
        return task;
    }

    @Test
    void recalculateMilestoneShouldCompleteWhenAllActiveTasksAreCompleted() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        Milestone milestone = createMilestone(10L, goal, "IN_PROGRESS");

        when(milestoneRepository.findById(10L)).thenReturn(Optional.of(milestone));
        when(taskRepository.findByMilestoneId(10L))
                .thenReturn(List.of(createTask("COMPLETED"), createTask("COMPLETED")));
        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(List.of(milestone));

        planningProgressService.recalculateMilestone(10L);

        assertEquals("COMPLETED", milestone.getStatus());
        assertNotNull(milestone.getCompletedAt());
        assertEquals("COMPLETED", goal.getStatus());
        verify(milestoneRepository).save(milestone);
        verify(goalRepository).save(goal);
    }

    @Test
    void recalculateMilestoneShouldPreserveExistingCompletedAt() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        Milestone milestone = createMilestone(10L, goal, "COMPLETED");
        LocalDateTime completedAt = LocalDateTime.of(2026, 1, 10, 12, 0);
        milestone.setCompletedAt(completedAt);

        when(milestoneRepository.findById(10L)).thenReturn(Optional.of(milestone));
        when(taskRepository.findByMilestoneId(10L))
                .thenReturn(List.of(createTask("COMPLETED")));
        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(List.of(milestone));

        planningProgressService.recalculateMilestone(10L);

        assertEquals("COMPLETED", milestone.getStatus());
        assertEquals(completedAt, milestone.getCompletedAt());
    }

    @Test
    void recalculateMilestoneShouldBecomeInProgressWhenTaskIsInProgress() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        Milestone milestone = createMilestone(10L, goal, "NOT_STARTED");

        when(milestoneRepository.findById(10L)).thenReturn(Optional.of(milestone));
        when(taskRepository.findByMilestoneId(10L))
                .thenReturn(List.of(createTask("COMPLETED"), createTask("IN_PROGRESS")));
        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(List.of(milestone));

        planningProgressService.recalculateMilestone(10L);

        assertEquals("IN_PROGRESS", milestone.getStatus());
        assertNull(milestone.getCompletedAt());
    }

    @Test
    void recalculateMilestoneShouldBecomeInProgressWhenTaskIsTodo() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        Milestone milestone = createMilestone(10L, goal, "COMPLETED");

        when(milestoneRepository.findById(10L)).thenReturn(Optional.of(milestone));
        when(taskRepository.findByMilestoneId(10L))
                .thenReturn(List.of(createTask("TODO")));
        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(List.of(milestone));

        planningProgressService.recalculateMilestone(10L);

        assertEquals("IN_PROGRESS", milestone.getStatus());
        assertNull(milestone.getCompletedAt());
    }

    @Test
    void recalculateMilestoneShouldBecomeNotStartedWhenAllTasksAreCancelled() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        Milestone milestone = createMilestone(10L, goal, "COMPLETED");
        milestone.setCompletedAt(LocalDateTime.now());

        when(milestoneRepository.findById(10L)).thenReturn(Optional.of(milestone));
        when(taskRepository.findByMilestoneId(10L))
                .thenReturn(List.of(createTask("CANCELLED"), createTask("CANCELLED")));
        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(List.of(milestone));

        planningProgressService.recalculateMilestone(10L);

        assertEquals("NOT_STARTED", milestone.getStatus());
        assertNull(milestone.getCompletedAt());
    }

    @Test
    void recalculateMilestoneShouldBecomeNotStartedWhenThereAreNoTasks() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        Milestone milestone = createMilestone(10L, goal, "IN_PROGRESS");

        when(milestoneRepository.findById(10L)).thenReturn(Optional.of(milestone));
        when(taskRepository.findByMilestoneId(10L)).thenReturn(List.of());
        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(List.of(milestone));

        planningProgressService.recalculateMilestone(10L);

        assertEquals("NOT_STARTED", milestone.getStatus());
        assertNull(milestone.getCompletedAt());
    }

    @Test
    void recalculateMilestoneShouldIgnoreCancelledTasks() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        Milestone milestone = createMilestone(10L, goal, "NOT_STARTED");

        when(milestoneRepository.findById(10L)).thenReturn(Optional.of(milestone));
        when(taskRepository.findByMilestoneId(10L))
                .thenReturn(List.of(createTask("COMPLETED"), createTask("CANCELLED")));
        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(List.of(milestone));

        planningProgressService.recalculateMilestone(10L);

        assertEquals("COMPLETED", milestone.getStatus());
        assertNotNull(milestone.getCompletedAt());
    }

    @Test
    void recalculateMilestoneShouldDoNothingWhenMilestoneDoesNotExist() {
        when(milestoneRepository.findById(10L)).thenReturn(Optional.empty());

        planningProgressService.recalculateMilestone(10L);

        verify(taskRepository, never()).findByMilestoneId(anyLong());
        verify(milestoneRepository, never()).save(any());
        verifyNoInteractions(goalRepository);
    }

    @Test
    void recalculateGoalShouldCompleteWhenAllActiveMilestonesAreCompleted() {
        Goal goal = createGoal(1L, "IN_PROGRESS");
        List<Milestone> milestones = List.of(
                createMilestone(10L, goal, "COMPLETED"),
                createMilestone(11L, goal, "COMPLETED")
        );

        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(milestones);

        planningProgressService.recalculateGoal(1L);

        assertEquals("COMPLETED", goal.getStatus());
        verify(goalRepository).save(goal);
    }

    @Test
    void recalculateGoalShouldBecomeInProgressWhenAnyMilestoneIsInProgress() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        List<Milestone> milestones = List.of(
                createMilestone(10L, goal, "COMPLETED"),
                createMilestone(11L, goal, "IN_PROGRESS"),
                createMilestone(12L, goal, "NOT_STARTED")
        );

        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(milestones);

        planningProgressService.recalculateGoal(1L);

        assertEquals("IN_PROGRESS", goal.getStatus());
        verify(goalRepository).save(goal);
    }

    @Test
    void recalculateGoalShouldBecomeNotStartedWhenAllMilestonesAreNotStarted() {
        Goal goal = createGoal(1L, "COMPLETED");
        List<Milestone> milestones = List.of(
                createMilestone(10L, goal, "NOT_STARTED"),
                createMilestone(11L, goal, "NOT_STARTED")
        );

        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(milestones);

        planningProgressService.recalculateGoal(1L);

        assertEquals("NOT_STARTED", goal.getStatus());
        verify(goalRepository).save(goal);
    }

    @Test
    void recalculateGoalShouldIgnoreCancelledMilestones() {
        Goal goal = createGoal(1L, "NOT_STARTED");
        List<Milestone> milestones = List.of(
                createMilestone(10L, goal, "COMPLETED"),
                createMilestone(11L, goal, "CANCELLED")
        );

        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(milestones);

        planningProgressService.recalculateGoal(1L);

        assertEquals("COMPLETED", goal.getStatus());
        verify(goalRepository).save(goal);
    }

    @Test
    void recalculateGoalShouldBecomeNotStartedWhenAllMilestonesAreCancelled() {
        Goal goal = createGoal(1L, "IN_PROGRESS");
        List<Milestone> milestones = List.of(
                createMilestone(10L, goal, "CANCELLED"),
                createMilestone(11L, goal, "CANCELLED")
        );

        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(milestones);

        planningProgressService.recalculateGoal(1L);

        assertEquals("NOT_STARTED", goal.getStatus());
        verify(goalRepository).save(goal);
    }

    @Test
    void recalculateGoalShouldNotChangeCancelledGoal() {
        Goal goal = createGoal(1L, "CANCELLED");

        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));

        planningProgressService.recalculateGoal(1L);

        verify(goalRepository, never()).save(any());
        verifyNoInteractions(milestoneRepository);
    }

    @Test
    void recalculateGoalShouldDoNothingWhenGoalDoesNotExist() {
        when(goalRepository.findById(1L)).thenReturn(Optional.empty());

        planningProgressService.recalculateGoal(1L);

        verify(goalRepository, never()).save(any());
        verifyNoInteractions(milestoneRepository);
    }

    @Test
    void recalculateGoalShouldBecomeNotStartedWhenThereAreNoMilestones() {
        Goal goal = createGoal(1L, "IN_PROGRESS");

        when(goalRepository.findById(1L)).thenReturn(Optional.of(goal));
        when(milestoneRepository.findByGoalIdOrderBySequenceNumber(1L))
                .thenReturn(List.of());

        planningProgressService.recalculateGoal(1L);

        assertEquals("NOT_STARTED", goal.getStatus());
        verify(goalRepository).save(goal);
    }
}