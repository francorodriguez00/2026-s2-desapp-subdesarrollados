package com.furbo.service.admin;

import java.util.List;

public enum JobType {
    PLAYERS_SYNC("Actualizar jugadores", List.of(
        JobStepType.FOOTBALL_DATA,
        JobStepType.WHOSCORED_SCRAPING,
        JobStepType.CACHE_REPLACE,
        JobStepType.WHOSCORED_IMPORT,
        JobStepType.RECALCULATE
    )),
    FOOTBALL_DATA("Traer jugadores de football-data", List.of(
        JobStepType.FOOTBALL_DATA
    )),
    WHOSCORED("Actualizar estadísticas de WhoScored", List.of(
        JobStepType.WHOSCORED_SCRAPING,
        JobStepType.CACHE_REPLACE,
        JobStepType.WHOSCORED_IMPORT,
        JobStepType.RECALCULATE
    )),
    WHOSCORED_IMPORT("Importar cache de WhoScored", List.of(
        JobStepType.WHOSCORED_IMPORT,
        JobStepType.RECALCULATE
    )),
    RECALCULATE("Recalcular cotizaciones", List.of(
        JobStepType.RECALCULATE
    )),
    RELINK("Revincular jugadores de WhoScored", List.of(
        JobStepType.RELINK
    ));

    private final String description;
    private final List<JobStepType> steps;

    JobType(String description, List<JobStepType> steps) {
        this.description = description;
        this.steps = steps;
    }

    public String getDescription() {
        return description;
    }

    public List<JobStepType> getSteps() {
        return steps;
    }
}
