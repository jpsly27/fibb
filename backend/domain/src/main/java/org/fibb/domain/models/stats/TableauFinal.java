package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Phase;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Tableau de la phase finale : par tour, les séries (un ou plusieurs matchs entre deux équipes). */
public final class TableauFinal {

    public record Serie(Long equipeA, Long equipeB, int victoiresA, int victoiresB, List<Long> matchs,
                        Long vainqueur, boolean terminee) {
    }

    public record Tour(Phase phase, List<Serie> series) {
    }

    private TableauFinal() {
    }

    /**
     * @param victoiresPourGagner victoires nécessaires pour remporter une série, par phase (défaut : 1).
     */
    public static List<Tour> construire(List<Match> matchs, Map<Phase, Integer> victoiresPourGagner) {
        Map<Phase, List<Match>> parPhase = new TreeMap<>(Comparator.comparingInt(Phase::ordre));
        matchs.stream().filter(m -> m.phase().playoffs())
                .forEach(m -> parPhase.computeIfAbsent(m.phase(), k -> new ArrayList<>()).add(m));
        List<Tour> tours = new ArrayList<>();
        parPhase.forEach((phase, ms) -> {
            Map<String, List<Match>> parPaire = new LinkedHashMap<>();
            ms.stream().sorted(Comparator.comparing(Match::dateHeure, Comparator.nullsLast(Comparator.naturalOrder())))
                    .forEach(m -> parPaire.computeIfAbsent(cle(m), k -> new ArrayList<>()).add(m));
            int requis = victoiresPourGagner.getOrDefault(phase, 1);
            List<Serie> series = new ArrayList<>();
            parPaire.values().forEach(serie -> {
                Long a = serie.get(0).domicileId();
                Long b = serie.get(0).exterieurId();
                int va = (int) serie.stream().filter(m -> m.gagnePar(a)).count();
                int vb = (int) serie.stream().filter(m -> m.gagnePar(b)).count();
                boolean toutJoue = serie.stream().allMatch(Match::joue);
                Long vainqueur = va >= requis ? a : vb >= requis ? b
                        : toutJoue && va != vb ? (va > vb ? a : b) : null;
                series.add(new Serie(a, b, va, vb, serie.stream().map(Match::id).toList(), vainqueur,
                        vainqueur != null));
            });
            tours.add(new Tour(phase, series));
        });
        return tours;
    }

    private static String cle(Match m) {
        long x = Math.min(m.domicileId(), m.exterieurId());
        long y = Math.max(m.domicileId(), m.exterieurId());
        return x + "-" + y;
    }

    public static Long champion(List<Tour> tours) {
        return tours.stream().filter(t -> t.phase() == Phase.FINALE).findFirst()
                .flatMap(t -> t.series().stream().map(Serie::vainqueur).filter(Objects::nonNull).findFirst())
                .orElse(null);
    }
}
