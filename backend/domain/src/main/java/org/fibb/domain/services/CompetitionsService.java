package org.fibb.domain.services;

import org.fibb.domain.ddd.DomaineService;
import org.fibb.domain.exceptions.RessourceIntrouvableException;
import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Participation;
import org.fibb.domain.models.competitions.Phase;
import org.fibb.domain.models.referentiel.Saison;
import org.fibb.domain.models.stats.CalculClassement;
import org.fibb.domain.models.stats.CalculStats;
import org.fibb.domain.models.stats.CategorieStat;
import org.fibb.domain.models.stats.ControleFeuille;
import org.fibb.domain.models.stats.LigneClassement;
import org.fibb.domain.models.stats.Performance;
import org.fibb.domain.models.stats.StatsJoueur;
import org.fibb.domain.models.stats.TableauFinal;
import org.fibb.domain.models.vues.Vues;
import org.fibb.domain.ports.driven.CompetitionRepo;
import org.fibb.domain.ports.driven.ReferentielRepo;
import org.fibb.domain.ports.driver.ConsultationCompetitions;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Lecture des championnats : tout ce qui est classement ou statistique est calculé à la demande à partir des
 * résultats et des feuilles de match (rien n'est saisi deux fois).
 */
@DomaineService
public class CompetitionsService implements ConsultationCompetitions {

    static final String GENERAL = "Général";

    private final CompetitionRepo competitions;
    private final ReferentielRepo referentiel;

    public CompetitionsService(CompetitionRepo competitions, ReferentielRepo referentiel) {
        this.competitions = competitions;
        this.referentiel = referentiel;
    }

    @Override
    public List<Saison> saisons() {
        return referentiel.saisons();
    }

    @Override
    public List<Vues.ResumeCompetition> competitions(String saisonId) {
        String saison = saisonId != null ? saisonId
                : referentiel.saisonCourante().map(Saison::id).orElse(null);
        return competitions.competitions(saison).stream().map(this::resume).toList();
    }

    Vues.ResumeCompetition resume(Competition c) {
        List<Match> matchs = competitions.matchs(c.id());
        int joues = (int) matchs.stream().filter(Match::joue).count();
        Integer courante = journeeCourante(matchs);
        Long champion = TableauFinal.champion(TableauFinal.construire(matchs, victoiresRequises(matchs)));
        return new Vues.ResumeCompetition(c, competitions.participations(c.id()).size(), joues, matchs.size(),
                courante, champion);
    }

    /** Dernière journée jouée (ou la première si rien n'est joué). */
    static Integer journeeCourante(List<Match> matchs) {
        return matchs.stream().filter(Match::joue).map(Match::journee).filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(matchs.stream().map(Match::journee).filter(Objects::nonNull).min(Integer::compareTo).orElse(null));
    }

    @Override
    public Vues.VueCompetition competition(String id) {
        Competition c = charger(id);
        List<Match> matchs = competitions.matchs(id);
        List<Participation> participations = competitions.participations(id);
        Map<Integer, List<Match>> parJournee = new TreeMap<>();
        matchs.stream().filter(m -> m.journee() != null)
                .forEach(m -> parJournee.computeIfAbsent(m.journee(), k -> new ArrayList<>()).add(m));
        List<Vues.Journee> journees = parJournee.entrySet().stream().map(e -> {
            List<LocalDate> dates = e.getValue().stream().map(Match::dateHeure).filter(Objects::nonNull)
                    .map(LocalDateTime::toLocalDate).sorted().toList();
            return new Vues.Journee(e.getKey(), dates.isEmpty() ? null : dates.get(0),
                    dates.isEmpty() ? null : dates.get(dates.size() - 1),
                    (int) e.getValue().stream().filter(Match::joue).count(), e.getValue().size());
        }).toList();
        return new Vues.VueCompetition(resume(c), participations, journees,
                refs(participations.stream().map(Participation::equipeId).toList(), List.of(), List.of(c)));
    }

    @Override
    public Vues.VueClassement classement(String competitionId) {
        Competition c = charger(competitionId);
        List<Participation> participations = competitions.participations(competitionId);
        List<Match> saison = competitions.matchs(competitionId).stream()
                .filter(m -> m.phase() == Phase.SAISON_REGULIERE).toList();
        Map<String, List<LigneClassement>> classements = new LinkedHashMap<>();
        Map<String, List<Long>> groupes = participations.stream().filter(p -> p.groupe() != null)
                .collect(Collectors.groupingBy(Participation::groupe, TreeMap::new,
                        Collectors.mapping(Participation::equipeId, Collectors.toList())));
        if (groupes.size() > 1) {
            groupes.forEach((g, equipes) -> classements.put(g, CalculClassement.calculerAvecEvolution(equipes, saison)));
        } else {
            classements.put(GENERAL, CalculClassement.calculerAvecEvolution(
                    participations.stream().map(Participation::equipeId).toList(), saison));
        }
        return new Vues.VueClassement(c, classements, c.qualifiesPlayoffs(),
                refs(participations.stream().map(Participation::equipeId).toList(), List.of(), List.of(c)));
    }

    @Override
    public Vues.VueMatchs matchs(String competitionId, Integer journee, Long equipeId) {
        Competition c = charger(competitionId);
        List<Match> matchs = competitions.matchs(competitionId).stream()
                .filter(m -> journee == null || Objects.equals(m.journee(), journee))
                .filter(m -> equipeId == null || m.implique(equipeId))
                .sorted(parDate())
                .toList();
        return new Vues.VueMatchs(matchs, refs(equipesDe(matchs), List.of(), List.of(c)));
    }

    @Override
    public Vues.VueMatchs matchsEntre(LocalDate du, LocalDate au) {
        List<Match> matchs = competitions.matchsEntre(du.atStartOfDay(), au.atTime(LocalTime.MAX)).stream()
                .sorted(parDate()).toList();
        Set<String> ids = matchs.stream().map(Match::competitionId).collect(Collectors.toSet());
        List<Competition> cs = ids.stream().map(competitions::competition).flatMap(java.util.Optional::stream).toList();
        return new Vues.VueMatchs(matchs, refs(equipesDe(matchs), List.of(), cs));
    }

    @Override
    public Vues.VueStatsJoueurs statsJoueurs(String competitionId, CategorieStat tri) {
        Competition c = charger(competitionId);
        List<StatsJoueur> stats = new ArrayList<>(calculerStats(competitionId));
        CategorieStat cle = tri == null ? CategorieStat.POINTS : tri;
        stats.sort(Comparator.comparing((StatsJoueur s) -> cle.valeur(s.totaux()),
                Comparator.nullsLast(Comparator.reverseOrder())));
        Map<Long, Integer> numeros = numeros(competitions.effectif(competitionId, null));
        return new Vues.VueStatsJoueurs(c, stats, numeros,
                refs(stats.stream().map(StatsJoueur::equipeId).toList(), stats.stream().map(StatsJoueur::joueurId).toList(),
                        List.of(c)));
    }

    @Override
    public Vues.VueStatsEquipes statsEquipes(String competitionId) {
        Competition c = charger(competitionId);
        List<Long> equipes = competitions.participations(competitionId).stream().map(Participation::equipeId).toList();
        var stats = CalculStats.parEquipe(equipes, competitions.matchs(competitionId), competitions.lignes(competitionId));
        return new Vues.VueStatsEquipes(c, stats, refs(equipes, List.of(), List.of(c)));
    }

    @Override
    public Vues.VueLeaders leaders(String competitionId, int nombre) {
        Competition c = charger(competitionId);
        List<LigneStat> lignes = competitions.lignes(competitionId);
        List<StatsJoueur> stats = CalculStats.parJoueur(lignes, CalculStats.index(competitions.matchs(competitionId), Match::id));
        var leaders = CalculStats.tousLesLeaders(stats, CalculStats.feuillesParEquipe(lignes), nombre);
        List<Long> joueurs = leaders.values().stream().flatMap(List::stream).map(l -> l.joueurId()).toList();
        List<Long> equipes = leaders.values().stream().flatMap(List::stream).map(l -> l.equipeId()).toList();
        return new Vues.VueLeaders(c, leaders, refs(equipes, joueurs, List.of(c)));
    }

    @Override
    public Vues.VueRecords records(String competitionId, int nombre) {
        Competition c = charger(competitionId);
        List<Match> matchs = competitions.matchs(competitionId);
        Map<Long, Match> index = CalculStats.index(matchs, Match::id);
        var individuels = CalculStats.recordsIndividuels(competitions.lignes(competitionId), index, nombre);
        var collectifs = CalculStats.recordsCollectifs(matchs);
        List<Performance> toutes = Stream.concat(individuels.values().stream().flatMap(List::stream),
                collectifs.values().stream()).toList();
        return new Vues.VueRecords(c, individuels, collectifs, refs(
                toutes.stream().flatMap(p -> Stream.of(p.equipeId(), p.adversaireId())).toList(),
                toutes.stream().map(Performance::joueurId).toList(), List.of(c)));
    }

    @Override
    public Vues.VueJournee journee(String competitionId, int numero) {
        Competition c = charger(competitionId);
        List<Match> matchs = competitions.matchs(competitionId).stream()
                .filter(m -> Objects.equals(m.journee(), numero)).sorted(parDate()).toList();
        if (matchs.isEmpty()) {
            throw new RessourceIntrouvableException("Journée", numero);
        }
        Set<Long> ids = matchs.stream().map(Match::id).collect(Collectors.toSet());
        List<LigneStat> lignes = competitions.lignes(competitionId).stream()
                .filter(l -> ids.contains(l.matchId())).toList();
        List<Performance> meilleurs = CalculStats.meilleursDeLaJournee(lignes, CalculStats.index(matchs, Match::id), 5);
        return new Vues.VueJournee(c, numero, matchs, meilleurs,
                refs(equipesDe(matchs), meilleurs.stream().map(Performance::joueurId).toList(), List.of(c)));
    }

    @Override
    public Vues.VueTableau tableau(String competitionId) {
        Competition c = charger(competitionId);
        List<Match> matchs = competitions.matchs(competitionId);
        List<TableauFinal.Tour> tours = TableauFinal.construire(matchs, victoiresRequises(matchs));
        return new Vues.VueTableau(c, tours, TableauFinal.champion(tours),
                refs(equipesDe(matchs.stream().filter(m -> m.phase().playoffs()).toList()), List.of(), List.of(c)));
    }

    /** Format des séries déduit des matchs : victoires nécessaires = le plus grand nombre de victoires dans une série. */
    static Map<Phase, Integer> victoiresRequises(List<Match> matchs) {
        Map<Phase, Integer> requis = new HashMap<>();
        Map<String, Map<Long, Integer>> victoires = new HashMap<>();
        for (Match m : matchs) {
            if (!m.phase().playoffs() || m.vainqueurId() == null) {
                continue;
            }
            String cle = m.phase() + ":" + Math.min(m.domicileId(), m.exterieurId()) + "-" + Math.max(m.domicileId(), m.exterieurId());
            int v = victoires.computeIfAbsent(cle, k -> new HashMap<>()).merge(m.vainqueurId(), 1, Integer::sum);
            requis.merge(m.phase(), v, Math::max);
        }
        return requis;
    }

    @Override
    public Vues.FicheMatch match(Long id) {
        Match m = competitions.match(id).orElseThrow(() -> new RessourceIntrouvableException("Match", id));
        Competition c = charger(m.competitionId());
        List<LigneStat> lignes = competitions.lignesMatch(id);
        Map<Long, Integer> numeros = new HashMap<>();
        numeros.putAll(numeros(competitions.effectif(c.id(), m.domicileId())));
        numeros.putAll(numeros(competitions.effectif(c.id(), m.exterieurId())));
        var anomalies = lignes.isEmpty() ? ControleFeuille.verifier(m, List.of()).stream()
                .filter(a -> !a.code().equals("FEUILLE_MANQUANTE")).toList() : ControleFeuille.verifier(m, lignes);
        List<Match> confrontations = competitions.matchsEquipe(m.domicileId()).stream()
                .filter(x -> x.implique(m.exterieurId()) && !x.id().equals(id) && x.joue())
                .sorted(parDate().reversed()).limit(6).toList();
        Set<String> cids = new HashSet<>();
        cids.add(c.id());
        confrontations.forEach(x -> cids.add(x.competitionId()));
        List<Competition> cs = cids.stream().map(competitions::competition).flatMap(java.util.Optional::stream).toList();
        return new Vues.FicheMatch(m, lignes, numeros, anomalies, confrontations,
                refs(List.of(m.domicileId(), m.exterieurId()), lignes.stream().map(LigneStat::joueurId).toList(), cs));
    }

    List<StatsJoueur> calculerStats(String competitionId) {
        return CalculStats.parJoueur(competitions.lignes(competitionId),
                CalculStats.index(competitions.matchs(competitionId), Match::id));
    }

    Competition charger(String id) {
        return competitions.competition(id).orElseThrow(() -> new RessourceIntrouvableException("Compétition", id));
    }

    static Map<Long, Integer> numeros(List<JoueurEngage> effectif) {
        Map<Long, Integer> m = new HashMap<>();
        effectif.forEach(e -> {
            if (e.numero() != null) {
                m.put(e.joueurId(), e.numero());
            }
        });
        return m;
    }

    static Comparator<Match> parDate() {
        return Comparator.comparing(Match::dateHeure, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Match::id);
    }

    static List<Long> equipesDe(Collection<Match> matchs) {
        return matchs.stream().flatMap(m -> Stream.of(m.domicileId(), m.exterieurId())).distinct().toList();
    }

    Vues.Refs refs(Collection<Long> equipes, Collection<Long> joueurs, Collection<Competition> cs) {
        Set<Long> e = equipes.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> j = joueurs.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, Competition> c = new LinkedHashMap<>();
        cs.forEach(x -> c.put(x.id(), x));
        return new Vues.Refs(e.isEmpty() ? Map.of() : referentiel.equipes(e), j.isEmpty() ? Map.of() : referentiel.joueurs(j), c);
    }
}
