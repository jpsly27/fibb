package org.fibb.domain.models.stats;

import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/** Statistiques individuelles et collectives, leaders et records, à partir des matchs et des feuilles de match. */
public final class CalculStats {

    private CalculStats() {
    }

    /**
     * Statistiques par joueur. Un joueur transféré en cours de saison est rattaché à sa dernière équipe.
     */
    public static List<StatsJoueur> parJoueur(Collection<LigneStat> lignes, Map<Long, Match> matchs) {
        Map<Long, List<LigneStat>> parJoueur = lignes.stream()
                .collect(Collectors.groupingBy(LigneStat::joueurId, LinkedHashMap::new, Collectors.toList()));
        List<StatsJoueur> stats = new ArrayList<>();
        parJoueur.forEach((joueur, ls) -> {
            Long equipe = ls.stream()
                    .max(Comparator.comparing(l -> dateDe(matchs, l), Comparator.nullsFirst(Comparator.naturalOrder())))
                    .map(LigneStat::equipeId).orElse(null);
            stats.add(new StatsJoueur(joueur, equipe, Totaux.de(ls)));
        });
        stats.sort(Comparator.comparingDouble(StatsJoueur::pointsParMatch).reversed());
        return stats;
    }

    /**
     * Leaders d'une catégorie. Pour être classé, un joueur doit avoir joué au moins 40 % des matchs de son équipe
     * dont la feuille est saisie (et respecter le seuil de tentatives des catégories d'adresse). Hors points, seules
     * les feuilles complètes comptent : {@code feuillesParEquipe} est alors calculé sur celles-ci.
     */
    public static List<Leader> leaders(CategorieStat categorie, List<StatsJoueur> stats,
                                       Map<Long, Integer> feuillesParEquipe, int nombre) {
        ToIntFunction<StatsJoueur> matchs = categorie.demandeFeuilleComplete()
                ? s -> s.totaux().matchsDetailles() : StatsJoueur::matchs;
        List<StatsJoueur> classables = stats.stream()
                .filter(s -> matchs.applyAsInt(s) > 0)
                .filter(s -> matchs.applyAsInt(s) >= Math.max(1,
                        (int) Math.ceil(0.4 * feuillesParEquipe.getOrDefault(s.equipeId(), 0))))
                .filter(s -> categorie.qualifie(s.totaux()))
                .filter(s -> categorie.valeur(s.totaux()) != null)
                .sorted(Comparator.comparingDouble((StatsJoueur s) -> CategorieStat.tri(categorie).applyAsDouble(s.totaux()))
                        .reversed()
                        .thenComparing(s -> matchs.applyAsInt(s), Comparator.reverseOrder()))
                .limit(nombre)
                .toList();
        List<Leader> leaders = new ArrayList<>();
        int rang = 0;
        Double precedent = null;
        for (int i = 0; i < classables.size(); i++) {
            StatsJoueur s = classables.get(i);
            double v = categorie.valeur(s.totaux());
            if (!Objects.equals(precedent, v)) {
                rang = i + 1;
            }
            precedent = v;
            leaders.add(new Leader(rang, s.joueurId(), s.equipeId(), v, matchs.applyAsInt(s)));
        }
        return leaders;
    }

    /** Leaders de toutes les catégories ; une catégorie absente des feuilles saisies n'a aucun leader. */
    public static Map<CategorieStat, List<Leader>> tousLesLeaders(List<StatsJoueur> stats,
                                                                  Collection<LigneStat> lignes, int nombre) {
        Map<Long, Integer> feuilles = feuillesParEquipe(lignes);
        Map<Long, Integer> completes = feuillesParEquipe(lignes.stream().filter(LigneStat::detaillee).toList());
        Map<CategorieStat, List<Leader>> res = new EnumMap<>(CategorieStat.class);
        for (CategorieStat c : CategorieStat.values()) {
            res.put(c, leaders(c, stats, c.demandeFeuilleComplete() ? completes : feuilles, nombre));
        }
        return res;
    }

    /** Nombre de matchs avec feuille saisie, par équipe (selon les lignes données). */
    public static Map<Long, Integer> feuillesParEquipe(Collection<LigneStat> lignes) {
        Map<Long, java.util.Set<Long>> m = new HashMap<>();
        for (LigneStat l : lignes) {
            m.computeIfAbsent(l.equipeId(), k -> new java.util.HashSet<>()).add(l.matchId());
        }
        return m.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().size()));
    }

    /** Meilleures performances individuelles sur un match, par catégorie (records de la saison). */
    public static Map<CategorieStat, List<Performance>> recordsIndividuels(Collection<LigneStat> lignes,
                                                                           Map<Long, Match> matchs, int nombre) {
        Map<CategorieStat, List<Performance>> res = new EnumMap<>(CategorieStat.class);
        for (CategorieStat c : CategorieStat.values()) {
            if (c.pourcentage() || c == CategorieStat.MINUTES) {
                continue;
            }
            List<Performance> top = lignes.stream()
                    .filter(l -> c.surMatch(l) != null && c.surMatch(l) > 0)
                    .sorted(Comparator.comparingInt((LigneStat l) -> c.surMatch(l)).reversed()
                            .thenComparing(l -> dateDe(matchs, l), Comparator.nullsLast(Comparator.naturalOrder())))
                    .limit(nombre)
                    .map(l -> {
                        Match m = matchs.get(l.matchId());
                        return new Performance(c, c.surMatch(l), l.matchId(), l.joueurId(), l.equipeId(),
                                m == null ? null : m.adversaire(l.equipeId()), m == null ? null : m.dateHeure());
                    })
                    .toList();
            res.put(c, top);
        }
        return res;
    }

    /** Records collectifs : plus gros score, plus large victoire, match le plus prolifique. */
    public static Map<String, Performance> recordsCollectifs(Collection<Match> matchs) {
        Map<String, Performance> res = new LinkedHashMap<>();
        List<Match> joues = matchs.stream().filter(Match::joue)
                .filter(m -> m.statut() != org.fibb.domain.models.competitions.StatutMatch.FORFAIT).toList();
        joues.stream().flatMap(m -> java.util.stream.Stream.of(
                        new Performance(CategorieStat.POINTS, m.scoreDomicile(), m.id(), null, m.domicileId(), m.exterieurId(), m.dateHeure()),
                        new Performance(CategorieStat.POINTS, m.scoreExterieur(), m.id(), null, m.exterieurId(), m.domicileId(), m.dateHeure())))
                .max(Comparator.comparingDouble(Performance::valeur))
                .ifPresent(p -> res.put("PLUS_GROS_SCORE", p));
        joues.stream().max(Comparator.comparingInt(m -> Math.abs(m.scoreDomicile() - m.scoreExterieur())))
                .ifPresent(m -> {
                    Long v = m.vainqueurId();
                    res.put("PLUS_LARGE_VICTOIRE", new Performance(CategorieStat.POINTS,
                            Math.abs(m.scoreDomicile() - m.scoreExterieur()), m.id(), null, v, m.adversaire(v), m.dateHeure()));
                });
        joues.stream().max(Comparator.comparingInt(m -> m.scoreDomicile() + m.scoreExterieur()))
                .ifPresent(m -> res.put("MATCH_LE_PLUS_PROLIFIQUE", new Performance(CategorieStat.POINTS,
                        m.scoreDomicile() + m.scoreExterieur(), m.id(), null, m.domicileId(), m.exterieurId(), m.dateHeure())));
        return res;
    }

    /**
     * Équipe type d'une journée : les meilleures évaluations des matchs de cette journée ; les meilleurs marqueurs
     * quand les feuilles ne donnent que les points.
     */
    public static List<Performance> meilleursDeLaJournee(Collection<LigneStat> lignes, Map<Long, Match> matchs,
                                                         int nombre) {
        CategorieStat critere = lignes.stream().anyMatch(LigneStat::detaillee)
                ? CategorieStat.EVALUATION : CategorieStat.POINTS;
        return recordsIndividuels(lignes, matchs, nombre).getOrDefault(critere, List.of());
    }

    /** Totaux d'une équipe sur chacun de ses matchs avec feuille, cumulés (attaque) et ceux de ses adversaires (défense). */
    public static List<StatsEquipe> parEquipe(Collection<Long> equipes, Collection<Match> matchs,
                                              Collection<LigneStat> lignes) {
        Map<Long, Map<Long, List<LigneStat>>> parMatchEquipe = lignes.stream()
                .collect(Collectors.groupingBy(LigneStat::matchId, Collectors.groupingBy(LigneStat::equipeId)));
        List<StatsEquipe> res = new ArrayList<>();
        for (Long e : equipes) {
            int joues = 0;
            int victoires = 0;
            int pour = 0;
            int contre = 0;
            Totaux attaque = Totaux.VIDE;
            Totaux defense = Totaux.VIDE;
            for (Match m : matchs) {
                if (!m.joue() || !m.implique(e)) {
                    continue;
                }
                joues++;
                victoires += m.gagnePar(e) ? 1 : 0;
                pour += m.pointsPour(e);
                contre += m.pointsContre(e);
                Map<Long, List<LigneStat>> feuille = parMatchEquipe.get(m.id());
                if (feuille != null && feuille.containsKey(e) && feuille.containsKey(m.adversaire(e))) {
                    attaque = attaque.plus(Totaux.de(feuille.get(e)).commeUnMatch());
                    defense = defense.plus(Totaux.de(feuille.get(m.adversaire(e))).commeUnMatch());
                }
            }
            res.add(new StatsEquipe(e, joues, victoires, pour, contre, attaque, defense));
        }
        res.sort(Comparator.comparingDouble(StatsEquipe::pointsParMatch).reversed());
        return res;
    }

    private static java.time.LocalDateTime dateDe(Map<Long, Match> matchs, LigneStat l) {
        Match m = matchs.get(l.matchId());
        return m == null ? null : m.dateHeure();
    }

    public static <T> Map<Long, T> index(Collection<T> elements, Function<T, Long> id) {
        return elements.stream().collect(Collectors.toMap(id, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }
}
