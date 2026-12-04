package com.foco.planner.domain;

import java.time.LocalDate;
import java.util.Map;

public record WeeklySummary(
        LocalDate weekStart,
        LocalDate weekEnd,
        int totalMinutes,
        int sessionCount,
        Map<String, Integer> minutesByCategory
) {
    public WeeklySummary {
        minutesByCategory = Map.copyOf(minutesByCategory);
    }

    public int totalHours() {
        return totalMinutes / 60;
    }

    public int remainingMinutesInHour() {
        return totalMinutes % 60;
    }
}
