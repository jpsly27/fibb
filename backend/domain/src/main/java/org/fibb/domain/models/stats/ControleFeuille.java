package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Periode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Contrôles de cohérence d'une feuille de match, faits avant publication : c'est ce qui garantit que classements
 * et statistiques calculés automatiquement sont justes.
 */
public final class ControleFeuille {

    private static final int MINUTES_PAR_MATCH = 40;
    private static final int MINUTES_PAR_PROLONGATION = 5;

    private ControleFeuille() {
    }

    public static List<Anomalie> verifier(Match match, List<LigneStat> lignes) {
        List<Anomalie> anomalies = new ArrayList<>();
        if (match.joue() && match.periodes().size() >= 4) {
            int dom = match.periodes().stream().mapToInt(Periode::domicile).sum();
            int ext = match.periodes().stream().mapToInt(Periode::exterieur).sum();
            if (dom != match.scoreDomicile() || ext != match.scoreExterieur()) {
                anomalies.add(new Anomalie(Anomalie.Gravite.ERREUR, "PERIODES_INCOHERENTES",
                        "La somme des quarts-temps (" + dom + "-" + ext + ") ne correspond pas au score final ("
                                + match.scoreDomicile() + "-" + match.scoreExterieur() + ").", null, null));
            }
        }
        if (lignes.isEmpty()) {
            return anomalies;
        }
        Map<Long, List<LigneStat>> parEquipe = lignes.stream().collect(Collectors.groupingBy(LigneStat::equipeId));
        for (Long equipe : List.of(match.domicileId(), match.exterieurId())) {
            List<LigneStat> ls = parEquipe.getOrDefault(equipe, List.of());
            if (ls.isEmpty()) {
                anomalies.add(new Anomalie(Anomalie.Gravite.ERREUR, "FEUILLE_MANQUANTE",
                        "La feuille de cette équipe n'est pas saisie.", equipe, null));
                continue;
            }
            int points = ls.stream().mapToInt(LigneStat::points).sum();
            if (match.joue() && points != match.pointsPour(equipe)) {
                anomalies.add(new Anomalie(Anomalie.Gravite.ERREUR, "POINTS_INCOHERENTS",
                        "La somme des points des joueurs (" + points + ") ne correspond pas au score ("
                                + match.pointsPour(equipe) + ").", equipe, null));
            }
            int minutes = ls.stream().mapToInt(LigneStat::minutes).sum();
            int attendues = 5 * (MINUTES_PAR_MATCH + MINUTES_PAR_PROLONGATION * match.prolongations());
            if (minutes > 0 && Math.abs(minutes - attendues) > 5) {
                anomalies.add(new Anomalie(Anomalie.Gravite.ALERTE, "MINUTES_INCOHERENTES",
                        "Total des minutes : " + minutes + " (attendu : " + attendues + ").", equipe, null));
            }
            for (LigneStat l : ls) {
                if (l.tirs2Reussis() > l.tirs2Tentes() || l.tirs3Reussis() > l.tirs3Tentes()
                        || l.lfReussis() > l.lfTentes()) {
                    anomalies.add(new Anomalie(Anomalie.Gravite.ERREUR, "TIRS_IMPOSSIBLES",
                            "Plus de tirs réussis que de tirs tentés.", equipe, l.joueurId()));
                }
                if (l.fautes() > 5) {
                    anomalies.add(new Anomalie(Anomalie.Gravite.ERREUR, "FAUTES_IMPOSSIBLES",
                            "Plus de 5 fautes pour un joueur.", equipe, l.joueurId()));
                }
                if (l.minutes() > MINUTES_PAR_MATCH + MINUTES_PAR_PROLONGATION * match.prolongations()) {
                    anomalies.add(new Anomalie(Anomalie.Gravite.ERREUR, "MINUTES_IMPOSSIBLES",
                            "Un joueur ne peut pas jouer " + l.minutes() + " minutes.", equipe, l.joueurId()));
                }
            }
        }
        return anomalies;
    }

    public static boolean publiable(List<Anomalie> anomalies) {
        return anomalies.stream().noneMatch(a -> a.gravite() == Anomalie.Gravite.ERREUR);
    }
}
