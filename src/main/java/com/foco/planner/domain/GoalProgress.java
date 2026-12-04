package com.foco.planner.domain;

import java.time.LocalDate;

public record GoalProgress(
        StudyGoal goal,
        int studiedMinutes,
        int remainingMinutes,
        int percentage,
        LocalDate lastStudyDate
) {
    public boolean completed() {
        return studiedMinutes >= goal.targetMinutes();
    }

    public boolean overdue(LocalDate today) {
        return !completed() && !goal.archived() && goal.deadline().isBefore(today);
    }
}
