package com.foco.planner.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public record StudyGoal(
        UUID id,
        String title,
        String category,
        int targetMinutes,
        LocalDate deadline,
        LocalDateTime createdAt,
        boolean archived
) {
    public StudyGoal {
        Objects.requireNonNull(id, "id não pode ser nulo");
        title = requireText(title, "Título");
        category = requireText(category, "Categoria");
        if (targetMinutes < 1) {
            throw new IllegalArgumentException("A meta deve ser de pelo menos 1 minuto.");
        }
        Objects.requireNonNull(deadline, "Prazo não pode ser nulo");
        Objects.requireNonNull(createdAt, "Data de criação não pode ser nula");
    }

    public StudyGoal archive() {
        return new StudyGoal(id, title, category, targetMinutes, deadline, createdAt, true);
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " é obrigatório.");
        }
        String normalized = value.strip();
        if (normalized.indexOf('\n') >= 0 || normalized.indexOf('\r') >= 0) {
            throw new IllegalArgumentException(label + " deve ocupar apenas uma linha.");
        }
        return normalized;
    }
}
