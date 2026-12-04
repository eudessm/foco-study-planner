package com.foco.planner.app;

import com.foco.planner.application.StudyPlannerService;
import com.foco.planner.domain.GoalProgress;
import com.foco.planner.domain.StudyGoal;
import com.foco.planner.domain.StudySession;
import com.foco.planner.domain.WeeklySummary;
import com.foco.planner.infrastructure.CsvStudyRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

public final class Main {
    private final Scanner scanner;
    private final StudyPlannerService service;

    private Main(Scanner scanner, StudyPlannerService service) {
        this.scanner = scanner;
        this.service = service;
    }

    public static void main(String[] args) {
        boolean demoMode = args.length > 0 && "--demo".equals(args[0]);
        Path dataPath = demoMode
                ? (args.length > 1 ? Path.of(args[1]) : Path.of("data-demo"))
                : (args.length > 0 ? Path.of(args[0]) : Path.of("data"));
        try {
            Clock clock = Clock.systemDefaultZone();
            StudyPlannerService service = new StudyPlannerService(
                    new CsvStudyRepository(dataPath), clock);
            if (demoMode) {
                boolean seeded = DemoData.seedIfEmpty(service, LocalDate.now(clock));
                System.out.println(seeded
                        ? "Dados demonstrativos fictícios preparados em: " + dataPath
                        : "Usando os dados demonstrativos já existentes em: " + dataPath);
            }
            new Main(new Scanner(System.in), service).run();
        } catch (IOException exception) {
            System.err.println("Não foi possível abrir os dados do FOCO: " + exception.getMessage());
            System.exit(1);
        }
    }

    private void run() {
        System.out.println("\nFOCO | PLANEJADOR DE ESTUDOS");
        System.out.println("Organize metas. Registre sessões. Acompanhe seu progresso.\n");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = ask("Escolha uma opção: ");
            try {
                switch (choice) {
                    case "1" -> listGoals();
                    case "2" -> createGoal();
                    case "3" -> recordSession();
                    case "4" -> showWeeklySummary();
                    case "5" -> showRecentSessions();
                    case "6" -> archiveGoal();
                    case "0" -> running = false;
                    default -> System.out.println("Opção não reconhecida.");
                }
            } catch (IllegalArgumentException | IOException exception) {
                System.out.println("Não foi possível concluir: " + exception.getMessage());
            }
            System.out.println();
        }
        System.out.println("Seu progresso continua salvo. Até a próxima!");
    }

    private void printMenu() {
        System.out.println("──────────────────────────────────────");
        System.out.println("  1  Ver metas e progresso");
        System.out.println("  2  Criar meta de estudo");
        System.out.println("  3  Registrar sessão de estudo");
        System.out.println("  4  Resumo da semana");
        System.out.println("  5  Sessões recentes");
        System.out.println("  6  Arquivar meta");
        System.out.println("  0  Sair");
        System.out.println("──────────────────────────────────────");
    }

    private void listGoals() {
        List<GoalProgress> progress = service.listProgress(false);
        if (progress.isEmpty()) {
            System.out.println("\nAinda não há metas ativas. Crie sua primeira meta para começar.");
            return;
        }
        System.out.println("\nMETAS ATIVAS");
        for (GoalProgress item : progress) {
            StudyGoal goal = item.goal();
            String state = item.completed() ? "CONCLUÍDA"
                    : item.overdue(LocalDate.now()) ? "ATRASADA" : "EM ANDAMENTO";
            System.out.printf("\n%s%n%s | %s%n", goal.id(), goal.title(), goal.category());
            System.out.printf("%s min de %s min | %d%% | %s | prazo %s%n",
                    item.studiedMinutes(), goal.targetMinutes(), item.percentage(), state, goal.deadline());
            System.out.printf("Faltam %s min%n", item.remainingMinutes());
        }
    }

    private void createGoal() throws IOException {
        System.out.println("\nNOVA META");
        String title = ask("Título: ");
        String category = ask("Categoria (ex.: Java, SAP, Inglês): ");
        int target = askInt("Meta total em minutos: ");
        LocalDate deadline = askDate("Prazo (AAAA-MM-DD): ");
        StudyGoal goal = service.createGoal(title, category, target, deadline);
        System.out.println("Meta criada: " + goal.title() + " [" + goal.id() + "]");
    }

    private void recordSession() throws IOException {
        List<GoalProgress> goals = service.listProgress(false);
        if (goals.isEmpty()) {
            System.out.println("Crie uma meta antes de registrar uma sessão.");
            return;
        }
        System.out.println("\nMETAS DISPONÍVEIS");
        goals.forEach(item -> System.out.printf("%s | %s%n", item.goal().id(), item.goal().title()));
        UUID goalId = askUuid("ID da meta: ");
        LocalDate date = askDate("Data da sessão (AAAA-MM-DD): ");
        int duration = askInt("Duração em minutos: ");
        String note = ask("Anotação (opcional): ");
        StudySession session = service.recordSession(goalId, date, duration, note);
        System.out.println("Sessão registrada: " + session.durationMinutes() + " minutos.");
    }

    private void showWeeklySummary() {
        WeeklySummary summary = service.weeklySummary(LocalDate.now());
        System.out.printf("\nSEMANA | %s a %s%n", summary.weekStart(), summary.weekEnd());
        System.out.printf("%d sessão(ões) | %d h %02d min estudados%n",
                summary.sessionCount(), summary.totalHours(), summary.remainingMinutesInHour());
        if (summary.minutesByCategory().isEmpty()) {
            System.out.println("Nenhuma sessão registrada nesta semana.");
        } else {
            summary.minutesByCategory().entrySet().stream()
                    .sorted(java.util.Map.Entry.comparingByKey())
                    .forEach(entry -> System.out.printf("%-20s %4d min%n", entry.getKey(), entry.getValue()));
        }
    }

    private void showRecentSessions() {
        List<StudySession> sessions = service.recentSessions(10);
        if (sessions.isEmpty()) {
            System.out.println("\nNenhuma sessão registrada.");
            return;
        }
        System.out.println("\nÚLTIMAS SESSÕES");
        for (StudySession session : sessions) {
            String title = service.findGoal(session.goalId()).map(StudyGoal::title).orElse("Meta removida");
            System.out.printf("%s | %s | %d min | %s%n",
                    session.sessionDate(), title, session.durationMinutes(), session.note());
        }
    }

    private void archiveGoal() throws IOException {
        listGoals();
        UUID id = askUuid("ID da meta que deseja arquivar: ");
        service.archiveGoal(id);
        System.out.println("Meta arquivada.");
    }

    private String ask(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private int askInt(String prompt) {
        String value = ask(prompt);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Informe um número inteiro válido.");
        }
    }

    private LocalDate askDate(String prompt) {
        String value = ask(prompt);
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Data inválida. Use o formato AAAA-MM-DD.");
        }
    }

    private UUID askUuid(String prompt) {
        String value = ask(prompt);
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("ID inválido. Copie o UUID exibido na listagem.");
        }
    }
}
