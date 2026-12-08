package org.fibb.domain.models.stats;

import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import org.fibb.domain.models.competitions.LigneStat;

/**
 * Catégories de leaders et de records. Pour les moyennes, {@link #valeur} lit les totaux d'un joueur ;
 * pour les records sur un match, {@link #surMatch} lit une ligne de feuille de match.
 */
public enum CategorieStat {
    POINTS("Points", "pts", false),
    REBONDS("Rebonds", "reb", false),
    PASSES("Passes décisives", "pd", false),
    INTERCEPTIONS("Interceptions", "int", false),
    CONTRES("Contres", "ctr", false),
    EVALUATION("Évaluation", "éval", false),
    TROIS_POINTS("Tirs à 3 points réussis", "3pts", false),
    PCT_TIRS("Adresse aux tirs", "%", true),
    PCT_3PTS("Adresse à 3 points", "%", true),
    PCT_LF("Adresse aux lancers francs", "%", true),
    MINUTES("Minutes jouées", "min", false);

    private final String libelle;
    private final String unite;
    private final boolean pourcentage;

    CategorieStat(String libelle, String unite, boolean pourcentage) {
        this.libelle = libelle;
        this.unite = unite;
        this.pourcentage = pourcentage;
    }

    public String libelle() {
        return libelle;
    }

    public String unite() {
        return unite;
    }

    public boolean pourcentage() {
        return pourcentage;
    }

    /** Valeur d'un joueur sur la saison : moyenne par match, ou pourcentage. Null si non classable. */
    public Double valeur(Totaux t) {
        return switch (this) {
            case POINTS -> t.parMatch(t.points());
            case REBONDS -> t.parMatch(t.rebonds());
            case PASSES -> t.parMatch(t.passes());
            case INTERCEPTIONS -> t.parMatch(t.interceptions());
            case CONTRES -> t.parMatch(t.contres());
            case EVALUATION -> t.parMatch(t.evaluation());
            case TROIS_POINTS -> t.parMatch(t.tirs3Reussis());
            case MINUTES -> t.parMatch(t.minutes());
            case PCT_TIRS -> t.pctTirs();
            case PCT_3PTS -> t.pct3();
            case PCT_LF -> t.pctLf();
        };
    }

    /**
     * Seuil de tentatives pour figurer dans un classement d'adresse (par match joué) : évite qu'un joueur à 1/1
     * soit en tête.
     */
    public boolean qualifie(Totaux t) {
        return switch (this) {
            case PCT_TIRS -> t.tirsReussis() >= 2.5 * t.matchs();
            case PCT_3PTS -> t.tirs3Reussis() >= 0.8 * t.matchs();
            case PCT_LF -> t.lfReussis() >= 1.2 * t.matchs();
            default -> true;
        };
    }

    /** Valeur sur un match (records). Null pour les pourcentages, non retenus comme records. */
    public Integer surMatch(LigneStat l) {
        ToIntFunction<LigneStat> f = switch (this) {
            case POINTS -> LigneStat::points;
            case REBONDS -> LigneStat::rebonds;
            case PASSES -> LigneStat::passes;
            case INTERCEPTIONS -> LigneStat::interceptions;
            case CONTRES -> LigneStat::contres;
            case EVALUATION -> LigneStat::evaluation;
            case TROIS_POINTS -> LigneStat::tirs3Reussis;
            case MINUTES -> LigneStat::minutes;
            default -> null;
        };
        return f == null ? null : f.applyAsInt(l);
    }

    static ToDoubleFunction<Totaux> tri(CategorieStat c) {
        return t -> {
            Double v = c.valeur(t);
            return v == null ? Double.NEGATIVE_INFINITY : v;
        };
    }
}
