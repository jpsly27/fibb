package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.LigneStat;

import java.util.Collection;

/**
 * Cumul de lignes de feuilles de match (un joueur sur une saison, une équipe sur un match…).
 * Les points et l'évaluation sont recalculés à partir des tirs : jamais saisis.
 * <p>
 * {@code matchs} compte tous les matchs joués avec une feuille ; {@code matchsDetailles} seulement ceux dont la
 * feuille est complète. Les points se rapportent à {@code matchs}, tout le reste (rebonds, passes, évaluation,
 * adresse…) à {@code matchsDetailles} : une feuille « points par joueur » ne fait baisser aucune moyenne.
 */
public record Totaux(int matchs, int matchsDetailles, int titularisations, int minutes, int tirs2Reussis,
                     int tirs2Tentes, int tirs3Reussis, int tirs3Tentes, int lfReussis, int lfTentes,
                     int rebondsOffensifs, int rebondsDefensifs, int passes, int ballesPerdues, int interceptions,
                     int contres, int fautes, int fautesProvoquees, int plusMoins, int points, int evaluation,
                     int doubleDoubles, int tripleDoubles) {

    public static final Totaux VIDE = new Totaux(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

    public static Totaux de(Collection<LigneStat> lignes) {
        Totaux t = VIDE;
        for (LigneStat l : lignes) {
            t = t.plus(l);
        }
        return t;
    }

    /** Ajoute une ligne (compte un match si le joueur a participé). */
    public Totaux plus(LigneStat l) {
        int categories = l.categoriesADixOuPlus();
        boolean joue = l.aJoue();
        return new Totaux(matchs + (joue ? 1 : 0), matchsDetailles + (joue && l.detaillee() ? 1 : 0),
                titularisations + (l.titulaire() ? 1 : 0),
                minutes + l.minutes(), tirs2Reussis + l.tirs2Reussis(), tirs2Tentes + l.tirs2Tentes(),
                tirs3Reussis + l.tirs3Reussis(), tirs3Tentes + l.tirs3Tentes(), lfReussis + l.lfReussis(),
                lfTentes + l.lfTentes(), rebondsOffensifs + l.rebondsOffensifs(),
                rebondsDefensifs + l.rebondsDefensifs(), passes + l.passes(), ballesPerdues + l.ballesPerdues(),
                interceptions + l.interceptions(), contres + l.contres(), fautes + l.fautes(),
                fautesProvoquees + l.fautesProvoquees(), plusMoins + (l.plusMoins() == null ? 0 : l.plusMoins()),
                points + l.points(), evaluation + l.evaluation(), doubleDoubles + (categories >= 2 ? 1 : 0),
                tripleDoubles + (categories >= 3 ? 1 : 0));
    }

    /** Somme de deux cumuls (ex. une équipe sur plusieurs matchs) ; {@code matchs} s'additionne aussi. */
    public Totaux plus(Totaux o) {
        return new Totaux(matchs + o.matchs, matchsDetailles + o.matchsDetailles, titularisations + o.titularisations,
                minutes + o.minutes, tirs2Reussis + o.tirs2Reussis, tirs2Tentes + o.tirs2Tentes,
                tirs3Reussis + o.tirs3Reussis, tirs3Tentes + o.tirs3Tentes, lfReussis + o.lfReussis,
                lfTentes + o.lfTentes, rebondsOffensifs + o.rebondsOffensifs, rebondsDefensifs + o.rebondsDefensifs,
                passes + o.passes, ballesPerdues + o.ballesPerdues, interceptions + o.interceptions,
                contres + o.contres, fautes + o.fautes, fautesProvoquees + o.fautesProvoquees,
                plusMoins + o.plusMoins, points + o.points, evaluation + o.evaluation,
                doubleDoubles + o.doubleDoubles, tripleDoubles + o.tripleDoubles);
    }

    /** Les totaux d'une équipe sur UN match comptent pour un match, quel que soit le nombre de joueurs. */
    public Totaux commeUnMatch() {
        return new Totaux(1, matchsDetailles > 0 ? 1 : 0, 0, minutes, tirs2Reussis, tirs2Tentes, tirs3Reussis,
                tirs3Tentes, lfReussis, lfTentes, rebondsOffensifs, rebondsDefensifs, passes, ballesPerdues,
                interceptions, contres, fautes, fautesProvoquees, plusMoins, points, evaluation, 0, 0);
    }

    /** Au moins une feuille complète : rebonds, passes, évaluation, adresse… sont connus. */
    public boolean detaille() {
        return matchsDetailles > 0;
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

    public Double pctTirs() {
        return Calculs.pourcentage(tirsReussis(), tirsTentes());
    }

    public Double pct2() {
        return Calculs.pourcentage(tirs2Reussis, tirs2Tentes);
    }

    public Double pct3() {
        return Calculs.pourcentage(tirs3Reussis, tirs3Tentes);
    }

    public Double pctLf() {
        return Calculs.pourcentage(lfReussis, lfTentes);
    }

    /** Pourcentage effectif : (tirs réussis + 0,5 × 3 points réussis) / tirs tentés. */
    public Double pctEffectif() {
        return tirsTentes() == 0 ? null : Calculs.arrondi(100.0 * (tirsReussis() + 0.5 * tirs3Reussis) / tirsTentes());
    }

    /**
     * True shooting : points / (2 × (tirs tentés + 0,44 × lancers francs tentés)), avec les points des seules
     * feuilles complètes (ceux qui viennent des tirs comptés ici).
     */
    public Double pctReel() {
        double tentatives = tirsTentes() + 0.44 * lfTentes;
        int pointsDesTirs = 2 * tirs2Reussis + 3 * tirs3Reussis + lfReussis;
        return tentatives == 0 ? null : Calculs.arrondi(100.0 * pointsDesTirs / (2 * tentatives));
    }

    /** Moyenne par match joué (points). */
    public double parMatch(int valeur) {
        return matchs == 0 ? 0 : Calculs.arrondi((double) valeur / matchs);
    }

    /** Moyenne par match à feuille complète (rebonds, passes, évaluation, minutes…). */
    public double parMatchDetaille(int valeur) {
        return matchsDetailles == 0 ? 0 : Calculs.arrondi((double) valeur / matchsDetailles);
    }
}
