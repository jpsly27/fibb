package org.fibb.domain.models.stats;

/**
 * Statistiques d'une équipe : résultats (tous les matchs joués) et, pour les matchs dont la feuille est saisie,
 * ses totaux ({@code attaque}) et ceux concédés à ses adversaires ({@code defense}).
 */
public record StatsEquipe(Long equipeId, int joues, int victoires, int pointsMarques, int pointsEncaisses,
                          Totaux attaque, Totaux defense) {

    public double pointsParMatch() {
        return joues == 0 ? 0 : Calculs.arrondi((double) pointsMarques / joues);
    }

    public double pointsEncaissesParMatch() {
        return joues == 0 ? 0 : Calculs.arrondi((double) pointsEncaisses / joues);
    }

    public int feuilles() {
        return attaque.matchs();
    }
}
