package org.fibb.domain.models.stats;

import java.util.List;

/**
 * Ligne du classement. {@code forme} : 5 derniers résultats, le plus récent en premier (« V » / « D »).
 * {@code serie} : série en cours (ex. « 4V »). {@code evolution} : places gagnées (+) ou perdues (−) depuis la
 * journée précédente, nul si inconnu.
 */
public record LigneClassement(int rang, Long equipeId, int joues, int victoires, int defaites, int forfaits,
                              int pointsMarques, int pointsEncaisses, int points, List<String> forme, String serie,
                              int victoiresDomicile, int defaitesDomicile, int victoiresExterieur,
                              int defaitesExterieur, Integer evolution) {

    public int difference() {
        return pointsMarques - pointsEncaisses;
    }

    public double pourcentageVictoires() {
        return joues == 0 ? 0 : Calculs.arrondi(100.0 * victoires / joues);
    }

    public double moyennePour() {
        return joues == 0 ? 0 : Calculs.arrondi((double) pointsMarques / joues);
    }

    public double moyenneContre() {
        return joues == 0 ? 0 : Calculs.arrondi((double) pointsEncaisses / joues);
    }

    public LigneClassement avecEvolution(Integer e) {
        return new LigneClassement(rang, equipeId, joues, victoires, defaites, forfaits, pointsMarques,
                pointsEncaisses, points, forme, serie, victoiresDomicile, defaitesDomicile, victoiresExterieur,
                defaitesExterieur, e);
    }
}
