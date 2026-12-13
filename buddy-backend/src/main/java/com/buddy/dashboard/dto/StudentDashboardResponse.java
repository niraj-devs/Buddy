package com.buddy.dashboard.dto;

public record StudentDashboardResponse(
        int topicsTracked,
        int topicsCompleted,
        int topicsInProgress,
        int skillsTracked,
        int skillsCompleted,
        int skillsInProgress,
        int evidenceSubmitted,
        int evidencePending,
        int goalsTracked,
        int goalsCompleted,
        int goalsInProgress,
        int tasksTracked,
        int tasksCompleted,
        int tasksInProgress,
        int revisionsTracked,
        int revisionsScheduled,
        int revisionsCompleted,
        int revisionsMissed
) {
}