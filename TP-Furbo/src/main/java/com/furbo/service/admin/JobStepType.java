package com.furbo.service.admin;

public enum JobStepType {
    FOOTBALL_DATA("Traer jugadores de football-data"),
    WHOSCORED_SCRAPING("Scraping de WhoScored"),
    CACHE_REPLACE("Reemplazar cache de WhoScored"),
    WHOSCORED_IMPORT("Importar estadísticas de WhoScored"),
    RECALCULATE("Recalcular cotizaciones"),
    RELINK("Revincular jugadores de WhoScored");

    private final String description;

    JobStepType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
