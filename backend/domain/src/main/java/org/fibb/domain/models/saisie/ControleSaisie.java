package org.fibb.domain.models.saisie;

import org.fibb.domain.exceptions.DonneesInvalidesException;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Periode;
import org.fibb.domain.models.competitions.StatutMatch;
import org.fibb.domain.models.stats.Anomalie;
import org.fibb.domain.models.stats.Anomalie.Gravite;
import org.fibb.domain.models.stats.ControleFeuille;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Contrôles d'une saisie, en deux niveaux.
 * <ul>
 *   <li>{@link #exigerValide} : données inexploitables (joueur hors effectif, nombre négatif…), refusées même en
 *   brouillon.</li>
 *   <li>{@link #verifier} : incohérences de basket. Une ERREUR bloque la publication (somme des points différente du
 *   score, égalité, match pas encore joué…), une ALERTE est signalée mais n'empêche pas de publier.</li>
 * </ul>
 */
public final class ControleSaisie {

    static final int SCORE_MAX = 250;
    static final int VALEUR_MAX = 150;
    static final int MINUTES_MAX = 70;
    static final int PERIODES_MAX = 10;
    /** Joueurs inscrits sur une feuille de match FIBA. */
    static final int JOUEURS_MAX = 12;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH'h'mm", Locale.FRENCH);

    private ControleSaisie() {
    }

    public static void exigerValide(Match m, SaisieFeuille s, Set<Long> effectifDomicile, Set<Long> effectifExterieur) {
        if (s.statut() != StatutMatch.TERMINE && s.statut() != StatutMatch.FORFAIT) {
            throw new DonneesInvalidesException("STATUT_INVALIDE",
                    "Une feuille se publie comme match joué ou comme forfait.");
        }
        if (s.forfait()) {
            if (s.forfaitEquipeId() == null || !m.implique(s.forfaitEquipeId())) {
                throw new DonneesInvalidesException("FORFAIT_INVALIDE", "Indiquez l'équipe déclarée forfait.");
            }
            return;
        }
        if (horsBornes(s.scoreDomicile(), SCORE_MAX) || horsBornes(s.scoreExterieur(), SCORE_MAX)) {
            throw new DonneesInvalidesException("SCORE_INVALIDE",
                    "Saisissez le score final des deux équipes (entre 0 et " + SCORE_MAX + ").");
        }
        Set<Integer> numeros = new HashSet<>();
        for (Periode p : s.periodes()) {
            if (p.numero() < 1 || p.numero() > PERIODES_MAX || !numeros.add(p.numero())
                    || horsBornes(p.domicile(), VALEUR_MAX) || horsBornes(p.exterieur(), VALEUR_MAX)) {
                throw new DonneesInvalidesException("PERIODES_INVALIDES", "Scores par période invalides.");
            }
        }
        for (int i = 1; i <= numeros.size(); i++) {
            if (!numeros.contains(i)) {
                throw new DonneesInvalidesException("PERIODES_INVALIDES", "Les périodes doivent se suivre (Q1, Q2…).");
            }
        }
        if (s.lignes().stream().map(LigneStat::detaillee).distinct().count() > 1) {
            throw new DonneesInvalidesException("FEUILLE_MIXTE",
                    "Une feuille est soit complète, soit « points par joueur » : pas les deux à la fois.");
        }
        Set<Long> vus = new HashSet<>();
        for (LigneStat l : s.lignes()) {
            Set<Long> effectif = Objects.equals(l.equipeId(), m.domicileId()) ? effectifDomicile
                    : Objects.equals(l.equipeId(), m.exterieurId()) ? effectifExterieur : null;
            if (effectif == null || l.joueurId() == null || !effectif.contains(l.joueurId())) {
                throw new DonneesInvalidesException("JOUEUR_HORS_EFFECTIF",
                        "Un joueur de la feuille n'est pas dans l'effectif de son équipe.",
                        Map.of("joueurId", String.valueOf(l.joueurId())));
            }
            if (!vus.add(l.joueurId())) {
                throw new DonneesInvalidesException("JOUEUR_EN_DOUBLE", "Un joueur figure deux fois sur la feuille.",
                        Map.of("joueurId", String.valueOf(l.joueurId())));
            }
            if (!l.detaillee() && horsBornes(l.pointsSeuls(), VALEUR_MAX)) {
                throw new DonneesInvalidesException("VALEUR_INVALIDE",
                        "Points invalides (entre 0 et " + VALEUR_MAX + ").");
            }
            if (horsBornes(l.minutes(), MINUTES_MAX)) {
                throw new DonneesInvalidesException("VALEUR_INVALIDE",
                        "Minutes jouées invalides (entre 0 et " + MINUTES_MAX + ").");
            }
            for (int v : new int[]{l.tirs2Reussis(), l.tirs2Tentes(), l.tirs3Reussis(), l.tirs3Tentes(),
                    l.lfReussis(), l.lfTentes(), l.rebondsOffensifs(), l.rebondsDefensifs(), l.passes(),
                    l.ballesPerdues(), l.interceptions(), l.contres(), l.fautes(), l.fautesProvoquees()}) {
                if (horsBornes(v, VALEUR_MAX)) {
                    throw new DonneesInvalidesException("VALEUR_INVALIDE",
                            "Les statistiques sont des nombres entiers positifs.");
                }
            }
        }
    }

    public static List<Anomalie> verifier(Match m, SaisieFeuille s, LocalDateTime maintenant) {
        List<Anomalie> anomalies = new ArrayList<>();
        if (m.dateHeure() != null && m.dateHeure().isAfter(maintenant)) {
            anomalies.add(new Anomalie(Gravite.ERREUR, "MATCH_A_VENIR",
                    "Ce match n'a pas encore eu lieu : il est programmé le " + DATE.format(m.dateHeure()) + ".",
                    null, null));
        }
        if (s.forfait() || s.scoreDomicile() == null || s.scoreExterieur() == null) {
            return trier(anomalies);
        }
        if (s.scoreDomicile().equals(s.scoreExterieur())) {
            anomalies.add(new Anomalie(Gravite.ERREUR, "EGALITE",
                    "Un match ne se termine pas sur une égalité : ajoutez la ou les prolongations.", null, null));
        }
        List<Periode> periodes = s.periodes();
        if (periodes.isEmpty()) {
            anomalies.add(new Anomalie(Gravite.ALERTE, "PERIODES_NON_SAISIES",
                    "Scores par quart-temps non saisis.", null, null));
        } else if (periodes.size() < 4) {
            anomalies.add(new Anomalie(Gravite.ERREUR, "PERIODES_INCOMPLETES",
                    "Saisissez les quatre quarts-temps.", null, null));
        } else if (periodes.size() > 4) {
            int dom = 0;
            int ext = 0;
            for (Periode p : periodes) {
                if (p.numero() <= 4) {
                    dom += p.domicile();
                    ext += p.exterieur();
                }
            }
            if (dom != ext) {
                anomalies.add(new Anomalie(Gravite.ERREUR, "PROLONGATION_INJUSTIFIEE",
                        "Une prolongation n'a lieu qu'en cas d'égalité après quatre quarts-temps (ici " + dom + "-"
                                + ext + ").", null, null));
            }
        }
        anomalies.addAll(ControleFeuille.verifier(s.appliqueeA(m), s.lignes()));
        if (s.lignes().isEmpty()) {
            anomalies.add(new Anomalie(Gravite.ALERTE, "STATISTIQUES_NON_SAISIES",
                    "Feuille de match non saisie : le classement sera à jour, pas les statistiques des joueurs.",
                    null, null));
        } else {
            for (Long equipe : List.of(m.domicileId(), m.exterieurId())) {
                long joueurs = s.lignes().stream().filter(l -> Objects.equals(l.equipeId(), equipe)).count();
                if (joueurs > JOUEURS_MAX) {
                    anomalies.add(new Anomalie(Gravite.ALERTE, "TROP_DE_JOUEURS",
                            joueurs + " joueurs inscrits (" + JOUEURS_MAX + " au plus sur une feuille FIBA).", equipe,
                            null));
                }
            }
        }
        return trier(anomalies);
    }

    public static boolean publiable(List<Anomalie> anomalies) {
        return ControleFeuille.publiable(anomalies);
    }

    /** Les erreurs d'abord. */
    private static List<Anomalie> trier(List<Anomalie> anomalies) {
        anomalies.sort(Comparator.comparing(Anomalie::gravite));
        return anomalies;
    }

    private static boolean horsBornes(Integer v, int max) {
        return v == null || v < 0 || v > max;
    }
}
