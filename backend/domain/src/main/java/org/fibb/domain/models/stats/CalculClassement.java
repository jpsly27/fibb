package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.Match;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * Classement d'un championnat selon le règlement officiel FIBA (annexe D) :
 * victoire 2 points, défaite 1 point, défaite par forfait 0 point.
 * Égalité de points : on départage les équipes à égalité sur les seuls matchs joués entre elles
 * (points de classement, puis différence, puis points marqués), puis sur tous les matchs (différence, puis points
 * marqués). Dès qu'un critère sépare une partie du groupe, les équipes encore à égalité repartent du premier
 * critère entre elles (D.1.3).
 */
public final class CalculClassement {

    private CalculClassement() {
    }

    /**
     * @param equipes équipes classées (même celles sans match joué)
     * @param matchs  matchs à prendre en compte (les matchs non joués sont ignorés)
     */
    public static List<LigneClassement> calculer(Collection<Long> equipes, Collection<Match> matchs) {
        Set<Long> ids = Set.copyOf(equipes);
        List<Match> joues = matchs.stream()
                .filter(Match::joue)
                .filter(m -> ids.contains(m.domicileId()) && ids.contains(m.exterieurId()))
                .sorted(Comparator.comparing(Match::dateHeure, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(Match::id, Comparator.nullsFirst(Comparator.naturalOrder())))
                .toList();
        Map<Long, Bilan> bilans = bilans(ids, joues);
        List<Long> ordre = new ArrayList<>(ids);
        ordre.sort(Comparator.comparingLong(Long::longValue));
        ordre = parPoints(ordre, joues, bilans);
        List<LigneClassement> lignes = new ArrayList<>();
        int rang = 0;
        for (Long id : ordre) {
            Bilan b = bilans.get(id);
            lignes.add(new LigneClassement(++rang, id, b.joues, b.victoires, b.defaites, b.forfaits, b.pour,
                    b.contre, b.points, b.forme(), b.serie(), b.vDom, b.dDom, b.vExt, b.dExt, null));
        }
        return lignes;
    }

    /** Classement avec l'évolution des places depuis la journée précédente (dernière date de match jouée). */
    public static List<LigneClassement> calculerAvecEvolution(Collection<Long> equipes, Collection<Match> matchs) {
        List<LigneClassement> actuel = calculer(equipes, matchs);
        List<Match> joues = matchs.stream().filter(Match::joue).toList();
        Integer derniere = joues.stream().map(Match::journee).filter(j -> j != null)
                .max(Integer::compareTo).orElse(null);
        if (derniere == null || derniere <= 1) {
            return actuel;
        }
        List<Match> avant = joues.stream().filter(m -> m.journee() != null && m.journee() < derniere).toList();
        Map<Long, Integer> rangsAvant = calculer(equipes, avant).stream()
                .collect(Collectors.toMap(LigneClassement::equipeId, LigneClassement::rang));
        return actuel.stream()
                .map(l -> l.avecEvolution(rangsAvant.get(l.equipeId()) - l.rang()))
                .toList();
    }

    private static List<Long> parPoints(List<Long> equipes, List<Match> joues, Map<Long, Bilan> bilans) {
        Map<Integer, List<Long>> groupes = equipes.stream()
                .collect(Collectors.groupingBy(e -> bilans.get(e).points, LinkedHashMap::new, Collectors.toList()));
        return groupes.entrySet().stream()
                .sorted(Map.Entry.<Integer, List<Long>>comparingByKey().reversed())
                .flatMap(e -> departager(e.getValue(), joues, bilans).stream())
                .toList();
    }

    private static List<Long> departager(List<Long> groupe, List<Match> joues, Map<Long, Bilan> generaux) {
        if (groupe.size() < 2) {
            return groupe;
        }
        Set<Long> membres = Set.copyOf(groupe);
        List<Match> entreEux = joues.stream()
                .filter(m -> membres.contains(m.domicileId()) && membres.contains(m.exterieurId()))
                .toList();
        Map<Long, Bilan> particuliers = bilans(membres, entreEux);
        List<ToIntFunction<Long>> criteres = List.of(
                e -> particuliers.get(e).points,
                e -> particuliers.get(e).difference(),
                e -> particuliers.get(e).pour,
                e -> generaux.get(e).difference(),
                e -> generaux.get(e).pour);
        for (ToIntFunction<Long> critere : criteres) {
            Map<Integer, List<Long>> parValeur = groupe.stream()
                    .collect(Collectors.groupingBy(critere::applyAsInt, LinkedHashMap::new, Collectors.toList()));
            if (parValeur.size() > 1) {
                return parValeur.entrySet().stream()
                        .sorted(Map.Entry.<Integer, List<Long>>comparingByKey().reversed())
                        .flatMap(e -> departager(e.getValue(), joues, generaux).stream())
                        .toList();
            }
        }
        // Égalité parfaite : ordre stable (le règlement prévoit un tirage au sort).
        return groupe;
    }

    private static Map<Long, Bilan> bilans(Set<Long> equipes, List<Match> joues) {
        Map<Long, Bilan> bilans = new HashMap<>();
        equipes.forEach(e -> bilans.put(e, new Bilan()));
        for (Match m : joues) {
            Bilan dom = bilans.get(m.domicileId());
            Bilan ext = bilans.get(m.exterieurId());
            if (dom == null || ext == null) {
                continue;
            }
            dom.ajouter(m, m.domicileId());
            ext.ajouter(m, m.exterieurId());
        }
        return bilans;
    }

    private static final class Bilan {
        int joues;
        int victoires;
        int defaites;
        int forfaits;
        int pour;
        int contre;
        int points;
        int vDom;
        int dDom;
        int vExt;
        int dExt;
        final List<Boolean> resultats = new ArrayList<>();

        void ajouter(Match m, Long equipe) {
            joues++;
            pour += m.pointsPour(equipe);
            contre += m.pointsContre(equipe);
            boolean gagne = m.gagnePar(equipe);
            boolean domicile = m.domicile(equipe);
            if (gagne) {
                victoires++;
                points += 2;
                if (domicile) {
                    vDom++;
                } else {
                    vExt++;
                }
            } else {
                defaites++;
                if (m.forfaitDe(equipe)) {
                    forfaits++;
                } else {
                    points += 1;
                }
                if (domicile) {
                    dDom++;
                } else {
                    dExt++;
                }
            }
            resultats.add(gagne);
        }

        int difference() {
            return pour - contre;
        }

        List<String> forme() {
            List<String> f = new ArrayList<>();
            for (int i = resultats.size() - 1; i >= 0 && f.size() < 5; i--) {
                f.add(resultats.get(i) ? "V" : "D");
            }
            return f;
        }

        String serie() {
            if (resultats.isEmpty()) {
                return null;
            }
            boolean dernier = resultats.get(resultats.size() - 1);
            int n = 0;
            for (int i = resultats.size() - 1; i >= 0 && resultats.get(i) == dernier; i--) {
                n++;
            }
            return n + (dernier ? "V" : "D");
        }
    }
}
