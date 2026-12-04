package com.foco.planner.app;

import com.foco.planner.application.StudyPlannerService;
import com.foco.planner.domain.StudyGoal;

import java.io.IOException;
import java.time.LocalDate;

/** Creates a small, fictional dataset for portfolio demonstrations. */
public final class DemoData {
    private DemoData() { }

    public static boolean seedIfEmpty(StudyPlannerService service, LocalDate today) throws IOException {
        if (!service.listProgress(true).isEmpty()) {
            return false;
        }

        StudyGoal java = service.createGoal(
                "Java 21 — Fundamentos", "Java", 480, today.plusDays(21));
        StudyGoal spring = service.createGoal(
                "Spring Boot — API REST", "Spring Boot", 360, today.plusDays(30));
        StudyGoal sap = service.createGoal(
                "SAP Fiori — Primeiros passos", "SAP Fiori", 240, today.plusDays(35));

        service.recordSession(java.id(), today.minusDays(2), 55, "POO, records e encapsulamento");
        service.recordSession(java.id(), today.minusDays(1), 70, "Coleções e Streams");
        service.recordSession(spring.id(), today.minusDays(1), 45, "Camadas e controllers REST");
        service.recordSession(sap.id(), today, 35, "Visão geral de SAPUI5 e Fiori");
        return true;
    }
}
