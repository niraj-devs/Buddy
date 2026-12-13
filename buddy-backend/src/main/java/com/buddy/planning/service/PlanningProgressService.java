package com.buddy.planning.service;

import com.buddy.planning.entity.Goal;
import com.buddy.planning.entity.Milestone;
import com.buddy.planning.entity.Task;
import com.buddy.planning.repository.GoalRepository;
import com.buddy.planning.repository.MilestoneRepository;
import com.buddy.planning.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlanningProgressService {

    private final GoalRepository goalRepository;
    private final MilestoneRepository milestoneRepository;
    private final TaskRepository taskRepository;

    public PlanningProgressService(
            GoalRepository goalRepository,
            MilestoneRepository milestoneRepository,
            TaskRepository taskRepository
    ) {
        this.goalRepository = goalRepository;
        this.milestoneRepository = milestoneRepository;
        this.taskRepository = taskRepository;
    }

    @Transactional
    public void recalculateMilestone(Long milestoneId) {
        Milestone milestone = milestoneRepository.findById(milestoneId)
                .orElse(null);

        if (milestone == null) {
            return;
        }

        List<Task> tasks = taskRepository.findByMilestoneId(milestoneId);

        if (tasks.isEmpty()) {
            return;
        }

        boolean allCompleted = tasks.stream()
                .allMatch(task -> "COMPLETED".equals(task.getStatus()));

        boolean hasProgress = tasks.stream()
                .anyMatch(task ->
                        "TODO".equals(task.getStatus())
                        || "IN_PROGRESS".equals(task.getStatus())
                        || "COMPLETED".equals(task.getStatus())
                );

        String newStatus = allCompleted
                ? "COMPLETED"
                : hasProgress ? "IN_PROGRESS" : "NOT_STARTED";

        milestone.setStatus(newStatus);
        milestone.setCompletedAt(
                "COMPLETED".equals(newStatus)
                        ? milestone.getCompletedAt() == null
                            ? LocalDateTime.now()
                            : milestone.getCompletedAt()
                        : null
        );

        milestoneRepository.save(milestone);

        recalculateGoal(milestone.getGoal().getId());
    }

    @Transactional
    public void recalculateGoal(Long goalId) {
        Goal goal = goalRepository.findById(goalId).orElse(null);

        if (goal == null || "CANCELLED".equals(goal.getStatus())) {
            return;
        }

        List<Milestone> milestones =
                milestoneRepository.findByGoalIdOrderBySequenceNumber(goalId);

        if (milestones.isEmpty()) {
            return;
        }

        boolean allCompleted = milestones.stream()
                .allMatch(milestone ->
                        "COMPLETED".equals(milestone.getStatus()));

        boolean hasProgress = milestones.stream()
                .anyMatch(milestone ->
                        "IN_PROGRESS".equals(milestone.getStatus())
                        || "COMPLETED".equals(milestone.getStatus()));

        goal.setStatus(
                allCompleted
                        ? "COMPLETED"
                        : hasProgress ? "IN_PROGRESS" : "NOT_STARTED"
        );

        goalRepository.save(goal);
    }
}