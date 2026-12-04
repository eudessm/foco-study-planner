package com.foco.planner.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public record StudySession(
        UUID id,
        UUID goalId,
        LocalDate sessionDate,
        int durationMinutes,
        String note,
        LocalDateTime createdAt
) {
    public StudySession {
        Objects.requireNonNull(id, "id não pode ser nulo");
        Objects.requireNonNull(goalId, "Meta vinculada é obrigatória");
        Objects.requireNonNull(sessionDate, "Data da sessão é obrigatória");
        if (durationMinutes < 1 || durationMinutes > 1_440) {
            throw new IllegalArgumentException("A duração deve ficar entre 1 e 1440 minutos.");
        }
        note = note == null ? "" : note.strip().replace('\n', ' ').replace('\r', ' ');
        Objects.requireNonNull(createdAt, "Data de registro não pode ser nula");
    }
}
