package com.foco.planner;

import com.foco.planner.application.StudyPlannerService;
import com.foco.planner.domain.GoalProgress;
import com.foco.planner.domain.StudyGoal;
import com.foco.planner.domain.WeeklySummary;
import com.foco.planner.infrastructure.CsvStudyRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Dependency-free verification runner used by scripts/test.ps1 and scripts/test.sh. */
public final class SmokeTest {
    private static int passed;

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("foco-smoke-");
        Clock clock = Clock.fixed(Instant.parse("2026-12-04T15:00:00Z"), ZoneId.of("America/Recife"));
        StudyPlannerService service = new StudyPlannerService(
                new CsvStudyRepository(root.resolve("data")), clock);

        StudyGoal java = service.createGoal("Java 21", "Java", 120, LocalDate.of(2026, 12, 31));
        check("goal created", service.listProgress(false).size() == 1);
        service.recordSession(java.id(), LocalDate.of(2026, 12, 1), 45, "POO, classes e \"objetos\"");
        service.recordSession(java.id(), LocalDate.of(2026, 12, 3), 90, "Coleções");

        GoalProgress progress = service.listProgress(false).getFirst();
        check("progress totals 135 minutes", progress.studiedMinutes() == 135);
        check("progress is capped at 100 percent", progress.percentage() == 100);
        check("remaining minutes never go below zero", progress.remainingMinutes() == 0);

        WeeklySummary summary = service.weeklySummary(LocalDate.of(2026, 12, 4));
        check("weekly summary counts two sessions", summary.sessionCount() == 2);
        check("weekly summary totals 135 minutes", summary.totalMinutes() == 135);

        StudyPlannerService restored = new StudyPlannerService(
                new CsvStudyRepository(root.resolve("data")), clock);
        check("data survives restart", restored.listProgress(false).getFirst().studiedMinutes() == 135);
        check("CSV keeps commas and quotes", restored.recentSessions(5).get(1).note()
                .equals("POO, classes e \"objetos\""));

        expect("duplicate active goal is rejected", IllegalArgumentException.class,
                () -> restored.createGoal("java 21", "Java", 60, LocalDate.of(2026, 12, 31)));
        expect("future session is rejected", IllegalArgumentException.class,
                () -> restored.recordSession(java.id(), LocalDate.of(2026, 12, 5), 20, "Future"));
        expect("session duration above one day is rejected", IllegalArgumentException.class,
                () -> restored.recordSession(java.id(), LocalDate.of(2026, 12, 4), 1441, "Too long"));

        restored.archiveGoal(java.id());
        check("archived goals are hidden by default", restored.listProgress(false).isEmpty());
        expect("archived goal cannot receive a session", IllegalArgumentException.class,
                () -> restored.recordSession(java.id(), LocalDate.of(2026, 12, 4), 20, "Archived"));

        System.out.printf("%nRESULT: %d checks passed, 0 failed.%n", passed);
    }

    private static void check(String label, boolean condition) {
        if (!condition) {
            throw new AssertionError("FAIL: " + label);
        }
        passed++;
        System.out.println("PASS " + label);
    }

    private static void expect(String label, Class<? extends Throwable> type, ThrowingAction action)
            throws Exception {
        try {
            action.run();
        } catch (Throwable exception) {
            if (type.isInstance(exception)) {
                check(label, true);
                return;
            }
            throw exception;
        }
        throw new AssertionError("FAIL: " + label + " (no exception thrown)");
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run() throws Exception;
    }
}
