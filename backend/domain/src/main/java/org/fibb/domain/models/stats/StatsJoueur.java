package org.fibb.domain.models.stats;

/** Statistiques d'un joueur sur une compétition (ou une carrière), calculées à partir des feuilles de match. */
public record StatsJoueur(Long joueurId, Long equipeId, Totaux totaux) {

    public int matchs() {
        return totaux.matchs();
    }

    public double pointsParMatch() {
        return totaux.parMatch(totaux.points());
    }

    public double rebondsParMatch() {
        return totaux.parMatch(totaux.rebonds());
    }

    public double passesParMatch() {
        return totaux.parMatch(totaux.passes());
    }

    public double evaluationParMatch() {
        return totaux.parMatch(totaux.evaluation());
    }

    public double minutesParMatch() {
        return totaux.parMatch(totaux.minutes());
    }
}
