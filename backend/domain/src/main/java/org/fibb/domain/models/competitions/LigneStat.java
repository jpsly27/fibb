package org.fibb.domain.models.competitions;

/**
 * Ligne d'une feuille de match : ce qu'un joueur a fait pendant un match. Ce sont les seules données saisies ;
 * points, rebonds, évaluation, pourcentages et toutes les statistiques s'en déduisent.
 * <p>
 * Deux sortes de feuilles :
 * <ul>
 *   <li><b>complète</b> (Ligue d'Or, FIBA LiveStats) : tirs, rebonds, passes… ; {@code pointsSeuls} est null et les
 *   points se calculent à partir des tirs ;</li>
 *   <li><b>points par joueur</b> (autres ligues, feuille remplie à la main) : seuls les points sont connus,
 *   {@code pointsSeuls} les porte et toutes les autres valeurs restent à 0. Une telle ligne ne compte que pour les
 *   statistiques de points : rien n'est déduit des zéros (pas d'évaluation, pas de rebonds…).</li>
 * </ul>
 */
public record LigneStat(Long matchId, Long equipeId, Long joueurId, boolean titulaire, int minutes,
                        int tirs2Reussis, int tirs2Tentes, int tirs3Reussis, int tirs3Tentes,
                        int lfReussis, int lfTentes, int rebondsOffensifs, int rebondsDefensifs, int passes,
                        int ballesPerdues, int interceptions, int contres, int fautes, int fautesProvoquees,
                        Integer plusMoins, Integer pointsSeuls) {

    /** Ligne d'une feuille complète. */
    public LigneStat(Long matchId, Long equipeId, Long joueurId, boolean titulaire, int minutes,
                     int tirs2Reussis, int tirs2Tentes, int tirs3Reussis, int tirs3Tentes,
                     int lfReussis, int lfTentes, int rebondsOffensifs, int rebondsDefensifs, int passes,
                     int ballesPerdues, int interceptions, int contres, int fautes, int fautesProvoquees,
                     Integer plusMoins) {
        this(matchId, equipeId, joueurId, titulaire, minutes, tirs2Reussis, tirs2Tentes, tirs3Reussis, tirs3Tentes,
                lfReussis, lfTentes, rebondsOffensifs, rebondsDefensifs, passes, ballesPerdues, interceptions, contres,
                fautes, fautesProvoquees, plusMoins, null);
    }

    /** Ligne d'une feuille « points par joueur » : le joueur a joué et marqué {@code points}. */
    public static LigneStat pointsSeulement(Long matchId, Long equipeId, Long joueurId, int points) {
        return new LigneStat(matchId, equipeId, joueurId, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, null,
                points);
    }

    /** La même ligne, rattachée au match donné (saisie du back-office). */
    public LigneStat pourMatch(Long id) {
        return new LigneStat(id, equipeId, joueurId, titulaire, minutes, tirs2Reussis, tirs2Tentes, tirs3Reussis,
                tirs3Tentes, lfReussis, lfTentes, rebondsOffensifs, rebondsDefensifs, passes, ballesPerdues,
                interceptions, contres, fautes, fautesProvoquees, plusMoins, pointsSeuls);
    }

    /** Ligne d'une feuille complète (sinon : points seulement). */
    public boolean detaillee() {
        return pointsSeuls == null;
    }

    public int points() {
        return detaillee() ? pointsDesTirs() : pointsSeuls;
    }

    /** Points calculés à partir des tirs réussis (0 pour une ligne « points seulement »). */
    public int pointsDesTirs() {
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
     * − tirs manqués − lancers francs manqués − balles perdues. 0 pour une ligne « points seulement » (non calculable).
     */
    public int evaluation() {
        if (!detaillee()) {
            return 0;
        }
        return points() + rebonds() + passes + interceptions + contres
                - (tirsTentes() - tirsReussis()) - (lfTentes - lfReussis) - ballesPerdues;
    }

    /** Nombre de catégories (points, rebonds, passes, interceptions, contres) à 10 ou plus (feuille complète). */
    public int categoriesADixOuPlus() {
        if (!detaillee()) {
            return 0;
        }
        int n = 0;
        for (int v : new int[]{points(), rebonds(), passes, interceptions, contres}) {
            if (v >= 10) {
                n++;
            }
        }
        return n;
    }

    /** Sur une feuille « points par joueur », seuls les joueurs entrés en jeu ont une ligne. */
    public boolean aJoue() {
        return !detaillee() || minutes > 0 || tirsTentes() > 0 || lfTentes > 0 || rebonds() > 0 || passes > 0
                || fautes > 0 || ballesPerdues > 0 || interceptions > 0 || contres > 0;
    }
}
