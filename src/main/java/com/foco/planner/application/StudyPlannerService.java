package com.foco.planner.application;

import com.foco.planner.domain.GoalProgress;
import com.foco.planner.domain.StudyGoal;
import com.foco.planner.domain.StudySession;
import com.foco.planner.domain.WeeklySummary;

import java.io.IOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class StudyPlannerService {
    private final StudyRepository repository;
    private final Clock clock;
    private List<StudyGoal> goals;
    private List<StudySession> sessions;

    public StudyPlannerService(StudyRepository repository, Clock clock) throws IOException {
        this.repository = repository;
        this.clock = clock;
        this.goals = new ArrayList<>(repository.loadGoals());
        this.sessions = new ArrayList<>(repository.loadSessions());
        validateLoadedData();
    }

    public StudyGoal createGoal(String title, String category, int targetMinutes, LocalDate deadline)
            throws IOException {
        String normalizedTitle = requireText(title, "Título");
        boolean duplicate = goals.stream().anyMatch(goal ->
                !goal.archived() && goal.title().equalsIgnoreCase(normalizedTitle));
        if (duplicate) {
            throw new IllegalArgumentException("Já existe uma meta ativa com esse título.");
        }

        StudyGoal goal = new StudyGoal(
                UUID.randomUUID(), normalizedTitle, category, targetMinutes,
                deadline, LocalDateTime.now(clock), false);
        List<StudyGoal> updated = new ArrayList<>(goals);
        updated.add(goal);
        repository.saveGoals(updated);
        goals = updated;
        return goal;
    }

    public StudySession recordSession(UUID goalId, LocalDate date, int durationMinutes, String note)
            throws IOException {
        StudyGoal goal = findGoal(goalId)
                .orElseThrow(() -> new IllegalArgumentException("Meta não encontrada."));
        if (goal.archived()) {
            throw new IllegalArgumentException("Não é possível registrar sessões em uma meta arquivada.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Informe a data da sessão.");
        }
        if (date.isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("A data da sessão não pode estar no futuro.");
        }

        StudySession session = new StudySession(
                UUID.randomUUID(), goalId, date, durationMinutes, note, LocalDateTime.now(clock));
        List<StudySession> updated = new ArrayList<>(sessions);
        updated.add(session);
        repository.saveSessions(updated);
        sessions = updated;
        return session;
    }

    public void archiveGoal(UUID goalId) throws IOException {
        int index = indexOfGoal(goalId);
        if (index < 0) {
            throw new IllegalArgumentException("Meta não encontrada.");
        }
        StudyGoal current = goals.get(index);
        if (current.archived()) {
            return;
        }
        List<StudyGoal> updated = new ArrayList<>(goals);
        updated.set(index, current.archive());
        repository.saveGoals(updated);
        goals = updated;
    }

    public List<GoalProgress> listProgress(boolean includeArchived) {
        LocalDate today = LocalDate.now(clock);
        return goals.stream()
                .filter(goal -> includeArchived || !goal.archived())
                .map(this::toProgress)
                .sorted(Comparator
                        .comparing((GoalProgress progress) -> progress.goal().archived())
                        .thenComparing(progress -> progress.goal().deadline())
                        .thenComparing(progress -> progress.goal().title().toLowerCase()))
                .toList();
    }

    public Optional<StudyGoal> findGoal(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return goals.stream().filter(goal -> goal.id().equals(id)).findFirst();
    }

    public List<StudySession> recentSessions(int limit) {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("O limite deve estar entre 1 e 100.");
        }
        return sessions.stream()
                .sorted(Comparator.comparing(StudySession::sessionDate, Comparator.reverseOrder())
                        .thenComparing(StudySession::createdAt, Comparator.reverseOrder()))
                .limit(limit)
                .toList();
    }

    public WeeklySummary weeklySummary(LocalDate referenceDate) {
        if (referenceDate == null) {
            throw new IllegalArgumentException("Informe uma data de referência.");
        }
        LocalDate start = referenceDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate end = start.plusDays(6);
        Map<UUID, StudyGoal> goalsById = new HashMap<>();
        goals.forEach(goal -> goalsById.put(goal.id(), goal));
        Map<String, Integer> byCategory = new HashMap<>();
        int minutes = 0;
        int count = 0;

        for (StudySession session : sessions) {
            if (!session.sessionDate().isBefore(start) && !session.sessionDate().isAfter(end)) {
                StudyGoal goal = goalsById.get(session.goalId());
                if (goal != null) {
                    minutes += session.durationMinutes();
                    count++;
                    byCategory.merge(goal.category(), session.durationMinutes(), Integer::sum);
                }
            }
        }
        return new WeeklySummary(start, end, minutes, count, byCategory);
    }

    private GoalProgress toProgress(StudyGoal goal) {
        int studied = sessions.stream()
                .filter(session -> session.goalId().equals(goal.id()))
                .mapToInt(StudySession::durationMinutes)
                .sum();
        int percentage = (int) Math.min(100, Math.round(studied * 100.0 / goal.targetMinutes()));
        LocalDate lastDate = sessions.stream()
                .filter(session -> session.goalId().equals(goal.id()))
                .map(StudySession::sessionDate)
                .max(LocalDate::compareTo)
                .orElse(null);
        return new GoalProgress(goal, studied, Math.max(0, goal.targetMinutes() - studied), percentage, lastDate);
    }

    private int indexOfGoal(UUID id) {
        for (int i = 0; i < goals.size(); i++) {
            if (goals.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private void validateLoadedData() throws IOException {
        Map<UUID, StudyGoal> goalMap = new HashMap<>();
        for (StudyGoal goal : goals) {
            if (goalMap.put(goal.id(), goal) != null) {
                throw new IOException("Arquivo de metas contém identificadores duplicados: " + goal.id());
            }
        }
        Map<UUID, Boolean> sessionIds = new HashMap<>();
        for (StudySession session : sessions) {
            if (!goalMap.containsKey(session.goalId())) {
                throw new IOException("Sessão referencia uma meta inexistente: " + session.goalId());
            }
            if (sessionIds.put(session.id(), Boolean.TRUE) != null) {
                throw new IOException("Arquivo de sessões contém identificadores duplicados: " + session.id());
            }
        }
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " é obrigatório.");
        }
        return value.trim();
    }
}
