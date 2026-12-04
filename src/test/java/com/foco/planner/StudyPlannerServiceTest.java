package com.foco.planner;

import com.foco.planner.application.StudyPlannerService;
import com.foco.planner.domain.GoalProgress;
import com.foco.planner.domain.StudyGoal;
import com.foco.planner.domain.WeeklySummary;
import com.foco.planner.infrastructure.CsvStudyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudyPlannerServiceTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-04T15:00:00Z"), ZoneId.of("America/Recife"));

    @TempDir
    Path tempDir;

    @Test
    void createsGoalAndRejectsDuplicateActiveTitle() throws Exception {
        StudyPlannerService service = service();
        StudyGoal goal = service.createGoal("Java 21", "Java", 600, LocalDate.of(2027, 1, 15));

        assertEquals("Java 21", goal.title());
        assertThrows(IllegalArgumentException.class,
                () -> service.createGoal(" java 21 ", "Java", 300, LocalDate.of(2027, 1, 20)));
    }

    @Test
    void calculatesProgressAndWeeklySummary() throws Exception {
        StudyPlannerService service = service();
        StudyGoal goal = service.createGoal("Fundamentos Java", "Java", 180, LocalDate.of(2026, 12, 31));
        service.recordSession(goal.id(), LocalDate.of(2026, 12, 1), 75, "POO, classes e objetos");
        service.recordSession(goal.id(), LocalDate.of(2026, 12, 3), 120, "Revisão de coleções");

        GoalProgress progress = service.listProgress(false).getFirst();
        assertEquals(195, progress.studiedMinutes());
        assertEquals(0, progress.remainingMinutes());
        assertEquals(100, progress.percentage());
        assertTrue(progress.completed());

        WeeklySummary summary = service.weeklySummary(LocalDate.of(2026, 12, 4));
        assertEquals(LocalDate.of(2026, 11, 30), summary.weekStart());
        assertEquals(195, summary.totalMinutes());
        assertEquals(2, summary.sessionCount());
        assertEquals(195, summary.minutesByCategory().get("Java").intValue());
    }

    @Test
    void persistsAndRestoresCsvValuesWithCommasAndQuotes() throws Exception {
        StudyPlannerService first = service();
        StudyGoal goal = first.createGoal("Java", "Backend", 120, LocalDate.of(2026, 12, 20));
        first.recordSession(goal.id(), LocalDate.of(2026, 12, 4), 40, "Revisão, com " + '"' + "aspas" + '"');

        StudyPlannerService restored = service();
        assertEquals(1, restored.listProgress(false).size());
        assertEquals(40, restored.listProgress(false).getFirst().studiedMinutes());
        assertEquals("Revisão, com \"aspas\"", restored.recentSessions(5).getFirst().note());
    }

    @Test
    void rejectsFutureSessionsAndArchivedGoals() throws Exception {
        StudyPlannerService service = service();
        StudyGoal goal = service.createGoal("Spring Boot", "Java", 300, LocalDate.of(2027, 1, 15));
        assertThrows(IllegalArgumentException.class,
                () -> service.recordSession(goal.id(), LocalDate.of(2026, 12, 5), 30, "Futuro"));

        service.archiveGoal(goal.id());
        assertFalse(service.listProgress(false).stream().anyMatch(item -> item.goal().id().equals(goal.id())));
        assertTrue(service.listProgress(true).stream().anyMatch(item -> item.goal().archived()));
        assertThrows(IllegalArgumentException.class,
                () -> service.recordSession(goal.id(), LocalDate.of(2026, 12, 4), 30, "Arquivada"));
    }

    @Test
    void validatesGoalAndSessionLimits() throws Exception {
        StudyPlannerService service = service();
        assertThrows(IllegalArgumentException.class,
                () -> service.createGoal(" ", "Java", 30, LocalDate.of(2026, 12, 30)));
        assertThrows(IllegalArgumentException.class,
                () -> service.createGoal("Java", "", 30, LocalDate.of(2026, 12, 30)));
        assertThrows(IllegalArgumentException.class,
                () -> service.createGoal("Java", "Backend", 0, LocalDate.of(2026, 12, 30)));

        StudyGoal goal = service.createGoal("Java", "Backend", 30, LocalDate.of(2026, 12, 30));
        assertThrows(IllegalArgumentException.class,
                () -> service.recordSession(goal.id(), LocalDate.of(2026, 12, 4), 1441, "Acima do limite"));
    }

    private StudyPlannerService service() throws Exception {
        return new StudyPlannerService(new CsvStudyRepository(tempDir.resolve("data")), CLOCK);
    }
}
