package org.fibb.domain.models.competitions;

/**
 * Ligne d'une feuille de match : ce qu'un joueur a fait pendant un match. Ce sont les seules données saisies ;
 * points, rebonds, évaluation, pourcentages et toutes les statistiques s'en déduisent.
 */
public record LigneStat(Long matchId, Long equipeId, Long joueurId, boolean titulaire, int minutes,
                        int tirs2Reussis, int tirs2Tentes, int tirs3Reussis, int tirs3Tentes,
                        int lfReussis, int lfTentes, int rebondsOffensifs, int rebondsDefensifs, int passes,
                        int ballesPerdues, int interceptions, int contres, int fautes, int fautesProvoquees,
                        Integer plusMoins) {

    /** La même ligne, rattachée au match donné (saisie du back-office). */
    public LigneStat pourMatch(Long id) {
        return new LigneStat(id, equipeId, joueurId, titulaire, minutes, tirs2Reussis, tirs2Tentes, tirs3Reussis,
                tirs3Tentes, lfReussis, lfTentes, rebondsOffensifs, rebondsDefensifs, passes, ballesPerdues,
                interceptions, contres, fautes, fautesProvoquees, plusMoins);
    }

    public int points() {
        return 2 * tirs2Reussis + 3 * tirs3Reussis + lfReussis;
    }

    public int tirsReussis() {
        return tirs2Reussis + tirs3Reussis;
    }

    public int tirsTentes() {
        return tirs2Tentes + tirs3Tentes;
    }

    public int rebonds() {
        return rebondsOffensifs + rebondsDefensifs;
    }

    /**
     * Évaluation FIBA : points + rebonds + passes + interceptions + contres
     * − tirs manqués − lancers francs manqués − balles perdues.
     */
    public int evaluation() {
        return points() + rebonds() + passes + interceptions + contres
                - (tirsTentes() - tirsReussis()) - (lfTentes - lfReussis) - ballesPerdues;
    }

    /** Nombre de catégories (points, rebonds, passes, interceptions, contres) à 10 ou plus. */
    public int categoriesADixOuPlus() {
        int n = 0;
        for (int v : new int[]{points(), rebonds(), passes, interceptions, contres}) {
            if (v >= 10) {
                n++;
            }
        }
        return n;
    }

    public boolean aJoue() {
        return minutes > 0 || tirsTentes() > 0 || lfTentes > 0 || rebonds() > 0 || passes > 0 || fautes > 0
                || ballesPerdues > 0 || interceptions > 0 || contres > 0;
    }
}
