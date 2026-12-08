package org.fibb.domain.models.stats;

/**
 * Incohérence relevée sur une feuille de match. Une ERREUR bloque la publication ; une ALERTE est signalée.
 */
public record Anomalie(Gravite gravite, String code, String message, Long equipeId, Long joueurId) {

    public enum Gravite {
        ERREUR,
        ALERTE
    }
}
