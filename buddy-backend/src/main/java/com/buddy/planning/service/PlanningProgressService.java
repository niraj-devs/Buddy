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

    /**
     * Recalculates milestone status based on its tasks.
     *
     * Business Rule: Cancelled tasks are treated as "abandoned" and excluded
     * from progress calculations. A task with CANCELLED status represents
     * work the user chose to drop and should not contribute to milestone progress.
     *
     * Progress calculation:
     * - All active tasks COMPLETED -> Milestone COMPLETED
     * - Any active task IN_PROGRESS/TODO -> Milestone IN_PROGRESS
     * - All active tasks NOT_STARTED or only CANCELLED -> Milestone NOT_STARTED
     */
    @Transactional
    public void recalculateMilestone(Long milestoneId) {
        Milestone milestone = milestoneRepository.findById(milestoneId)
                .orElse(null);

        if (milestone == null) {
            return;
        }

        List<Task> tasks = taskRepository.findByMilestoneId(milestoneId);

        // Filter out cancelled tasks - they represent abandoned work
        List<Task> activeTasks = tasks.stream()
                .filter(task -> !"CANCELLED".equals(task.getStatus()))
                .toList();

        if (activeTasks.isEmpty()) {
            // No active tasks means milestone is not started
            milestone.setStatus("NOT_STARTED");
            milestone.setCompletedAt(null);
        } else {
            boolean allCompleted = activeTasks.stream()
                    .allMatch(task -> "COMPLETED".equals(task.getStatus()));

            boolean hasProgress = activeTasks.stream()
                    .anyMatch(task ->
                            "TODO".equals(task.getStatus())
                            || "IN_PROGRESS".equals(task.getStatus())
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
        }

        milestoneRepository.save(milestone);

        recalculateGoal(milestone.getGoal().getId());
    }

    /**
     * Recalculates goal status based on its milestones.
     *
     * Business Rule: Cancelled milestones are treated as "abandoned" and excluded
     * from progress calculations. Goal status is derived from active milestones only.
     */
    @Transactional
    public void recalculateGoal(Long goalId) {
        Goal goal = goalRepository.findById(goalId).orElse(null);

        if (goal == null || "CANCELLED".equals(goal.getStatus())) {
            return;
        }

        List<Milestone> milestones =
                milestoneRepository.findByGoalIdOrderBySequenceNumber(goalId);

        // Filter out cancelled milestones - they represent abandoned work
        List<Milestone> activeMilestones = milestones.stream()
                .filter(milestone -> !"CANCELLED".equals(milestone.getStatus()))
                .toList();

        if (activeMilestones.isEmpty()) {
            goal.setStatus("NOT_STARTED");
            goalRepository.save(goal);
            return;
        }

        boolean allCompleted = activeMilestones.stream()
                .allMatch(milestone ->
                        "COMPLETED".equals(milestone.getStatus()));

        boolean hasProgress = activeMilestones.stream()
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