package com.foco.planner.infrastructure;

import com.foco.planner.application.StudyRepository;
import com.foco.planner.domain.StudyGoal;
import com.foco.planner.domain.StudySession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class CsvStudyRepository implements StudyRepository {
    private static final List<String> GOAL_HEADER = List.of(
            "id", "title", "category", "target_minutes", "deadline", "created_at", "archived");
    private static final List<String> SESSION_HEADER = List.of(
            "id", "goal_id", "session_date", "duration_minutes", "note", "created_at");

    private final Path dataDirectory;
    private final Path goalsFile;
    private final Path sessionsFile;

    public CsvStudyRepository(Path dataDirectory) throws IOException {
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
        this.goalsFile = this.dataDirectory.resolve("goals.csv");
        this.sessionsFile = this.dataDirectory.resolve("sessions.csv");
        Files.createDirectories(this.dataDirectory);
    }

    @Override
    public List<StudyGoal> loadGoals() throws IOException {
        List<List<String>> rows = readRows(goalsFile, GOAL_HEADER);
        List<StudyGoal> goals = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = requireColumns(rows.get(i), GOAL_HEADER.size(), goalsFile, i + 1);
            try {
                goals.add(new StudyGoal(
                        UUID.fromString(row.get(0)), row.get(1), row.get(2),
                        Integer.parseInt(row.get(3)), LocalDate.parse(row.get(4)),
                        LocalDateTime.parse(row.get(5)), parseBooleanStrict(row.get(6))));
            } catch (RuntimeException exception) {
                throw invalidRow(goalsFile, i + 1, exception);
            }
        }
        return List.copyOf(goals);
    }

    @Override
    public List<StudySession> loadSessions() throws IOException {
        List<List<String>> rows = readRows(sessionsFile, SESSION_HEADER);
        List<StudySession> sessions = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = requireColumns(rows.get(i), SESSION_HEADER.size(), sessionsFile, i + 1);
            try {
                sessions.add(new StudySession(
                        UUID.fromString(row.get(0)), UUID.fromString(row.get(1)),
                        LocalDate.parse(row.get(2)), Integer.parseInt(row.get(3)),
                        row.get(4), LocalDateTime.parse(row.get(5))));
            } catch (RuntimeException exception) {
                throw invalidRow(sessionsFile, i + 1, exception);
            }
        }
        return List.copyOf(sessions);
    }

    @Override
    public void saveGoals(List<StudyGoal> goals) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(Csv.encode(GOAL_HEADER));
        for (StudyGoal goal : goals) {
            lines.add(Csv.encode(List.of(
                    goal.id().toString(), goal.title(), goal.category(),
                    Integer.toString(goal.targetMinutes()), goal.deadline().toString(),
                    goal.createdAt().toString(), Boolean.toString(goal.archived()))));
        }
        writeAtomically(goalsFile, lines);
    }

    @Override
    public void saveSessions(List<StudySession> sessions) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(Csv.encode(SESSION_HEADER));
        for (StudySession session : sessions) {
            lines.add(Csv.encode(List.of(
                    session.id().toString(), session.goalId().toString(), session.sessionDate().toString(),
                    Integer.toString(session.durationMinutes()), session.note(), session.createdAt().toString())));
        }
        writeAtomically(sessionsFile, lines);
    }

    private List<List<String>> readRows(Path file, List<String> expectedHeader) throws IOException {
        if (Files.notExists(file)) {
            return List.of(expectedHeader);
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty()) {
            throw new IOException("Arquivo CSV vazio ou sem cabeçalho: " + file);
        }
        List<String> actualHeader = Csv.parse(lines.getFirst());
        if (!actualHeader.equals(expectedHeader)) {
            throw new IOException("Cabeçalho CSV inesperado em " + file + ". Esperado: " + expectedHeader);
        }
        List<List<String>> rows = new ArrayList<>();
        rows.add(actualHeader);
        for (int i = 1; i < lines.size(); i++) {
            if (!lines.get(i).isBlank()) {
                rows.add(Csv.parse(lines.get(i)));
            }
        }
        return rows;
    }

    private void writeAtomically(Path target, List<String> lines) throws IOException {
        Files.createDirectories(dataDirectory);
        Path temporary = dataDirectory.resolve(target.getFileName() + ".tmp-" + UUID.randomUUID());
        try {
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static boolean parseBooleanStrict(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException("valor booleano inválido: " + value);
    }

    private static List<String> requireColumns(List<String> row, int expected, Path file, int line)
            throws IOException {
        if (row.size() != expected) {
            throw new IOException("Quantidade de colunas inválida em " + file + ", linha " + line
                    + ": esperado " + expected + ", encontrado " + row.size());
        }
        return row;
    }

    private static IOException invalidRow(Path file, int line, RuntimeException cause) {
        return new IOException("Registro inválido em " + file + ", linha " + line + ": " + cause.getMessage(), cause);
    }

    private static final class Csv {
        private Csv() { }

        static String encode(List<String> values) {
            return values.stream().map(Csv::escape).collect(java.util.stream.Collectors.joining(","));
        }

        static List<String> parse(String line) throws IOException {
            List<String> fields = new ArrayList<>();
            StringBuilder field = new StringBuilder();
            boolean quoted = false;
            for (int i = 0; i < line.length(); i++) {
                char current = line.charAt(i);
                if (quoted) {
                    if (current == '"') {
                        if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                            field.append('"');
                            i++;
                        } else {
                            quoted = false;
                        }
                    } else {
                        field.append(current);
                    }
                } else if (current == ',') {
                    fields.add(field.toString());
                    field.setLength(0);
                } else if (current == '"') {
                    if (!field.isEmpty()) {
                        throw new IOException("Aspas em posição inválida no CSV.");
                    }
                    quoted = true;
                } else {
                    field.append(current);
                }
            }
            if (quoted) {
                throw new IOException("Campo CSV com aspas não finalizadas.");
            }
            fields.add(field.toString());
            return fields;
        }

        private static String escape(String value) {
            String safe = value == null ? "" : value;
            if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
                return "\"" + safe.replace("\"", "\"\"") + "\"";
            }
            return safe;
        }
    }
}
