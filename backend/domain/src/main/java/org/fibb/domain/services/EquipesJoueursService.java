package org.fibb.domain.services;

import org.fibb.domain.ddd.DomaineService;
import org.fibb.domain.exceptions.RessourceIntrouvableException;
import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.Participation;
import org.fibb.domain.models.competitions.Phase;
import org.fibb.domain.models.referentiel.Equipe;
import org.fibb.domain.models.referentiel.Joueur;
import org.fibb.domain.models.stats.CalculClassement;
import org.fibb.domain.models.stats.CalculStats;
import org.fibb.domain.models.stats.CategorieStat;
import org.fibb.domain.models.stats.LigneClassement;
import org.fibb.domain.models.stats.Performance;
import org.fibb.domain.models.stats.StatsEquipe;
import org.fibb.domain.models.stats.StatsJoueur;
import org.fibb.domain.models.stats.Totaux;
import org.fibb.domain.models.vues.Vues;
import org.fibb.domain.ports.driven.CompetitionRepo;
import org.fibb.domain.ports.driven.ContenusRepo;
import org.fibb.domain.ports.driven.ReferentielRepo;
import org.fibb.domain.ports.driver.ConsultationEquipesJoueurs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@DomaineService
public class EquipesJoueursService implements ConsultationEquipesJoueurs {

    private final CompetitionRepo competitions;
    private final ReferentielRepo referentiel;
    private final ContenusRepo contenus;

    public EquipesJoueursService(CompetitionRepo competitions, ReferentielRepo referentiel, ContenusRepo contenus) {
        this.competitions = competitions;
        this.referentiel = referentiel;
        this.contenus = contenus;
    }

    @Override
    public Vues.FicheEquipe equipe(String slugOuId, String competitionId) {
        Equipe equipe = (estId(slugOuId) ? referentiel.equipe(Long.parseLong(slugOuId)) : referentiel.equipeParSlug(slugOuId))
                .orElseThrow(() -> new RessourceIntrouvableException("Équipe", slugOuId));
        List<Competition> engagees = competitions.competitionsEquipe(equipe.id());
        Competition c = competitionId == null ? engagees.stream().findFirst().orElse(null)
                : engagees.stream().filter(x -> x.id().equals(competitionId)).findFirst()
                .orElseThrow(() -> new RessourceIntrouvableException("Compétition", competitionId));
        if (c == null) {
            return new Vues.FicheEquipe(equipe, engagees, null, null, List.of(), List.of(), List.of(), List.of(), null,
                    refs(List.of(equipe.id()), List.of(), engagees));
        }
        List<Match> matchs = competitions.matchs(c.id());
        List<LigneStat> lignes = competitions.lignes(c.id());
        List<Long> participants = competitions.participations(c.id()).stream().map(Participation::equipeId).toList();
        LigneClassement position = CalculClassement.calculer(participants,
                        matchs.stream().filter(m -> m.phase() == Phase.SAISON_REGULIERE).toList()).stream()
                .filter(l -> l.equipeId().equals(equipe.id())).findFirst().orElse(null);
        List<LigneStat> lignesEquipe = lignes.stream().filter(l -> l.equipeId().equals(equipe.id())).toList();
        List<StatsJoueur> stats = CalculStats.parJoueur(lignesEquipe, CalculStats.index(matchs, Match::id));
        List<JoueurEngage> effectif = competitions.effectif(c.id(), equipe.id());
        List<Match> calendrier = matchs.stream().filter(m -> m.implique(equipe.id()))
                .sorted(CompetitionsService.parDate()).toList();
        StatsEquipe se = CalculStats.parEquipe(List.of(equipe.id()), matchs, lignes).get(0);
        List<Long> joueurs = Stream.concat(effectif.stream().map(JoueurEngage::joueurId),
                stats.stream().map(StatsJoueur::joueurId)).toList();
        return new Vues.FicheEquipe(equipe, engagees, c, position, effectif, stats, competitions.staff(c.id(), equipe.id()),
                calendrier, se, refs(CompetitionsService.equipesDe(calendrier), joueurs, engagees));
    }

    @Override
    public Vues.FicheJoueur joueur(String slugOuId) {
        Joueur joueur = (estId(slugOuId) ? referentiel.joueur(Long.parseLong(slugOuId)) : referentiel.joueurParSlug(slugOuId))
                .orElseThrow(() -> new RessourceIntrouvableException("Joueur", slugOuId));
        List<JoueurEngage> engagements = competitions.engagementsJoueur(joueur.id());
        List<LigneStat> journal = competitions.lignesJoueur(joueur.id());
        Map<Long, Match> matchs = CalculStats.index(
                competitions.matchsParIds(journal.stream().map(LigneStat::matchId).toList()), Match::id);
        // Compétitions : celles de l'effectif et celles des feuilles de match
        Map<String, Competition> cs = new LinkedHashMap<>();
        Stream.concat(engagements.stream().map(JoueurEngage::competitionId),
                        matchs.values().stream().map(Match::competitionId))
                .distinct().map(competitions::competition).flatMap(Optional::stream)
                .sorted(Comparator.comparing(Competition::saisonId).reversed())
                .forEach(c -> cs.put(c.id(), c));
        List<Vues.SaisonJoueur> saisons = new ArrayList<>();
        for (Competition c : cs.values()) {
            List<LigneStat> ls = journal.stream()
                    .filter(l -> matchs.containsKey(l.matchId()) && matchs.get(l.matchId()).competitionId().equals(c.id()))
                    .toList();
            Optional<JoueurEngage> eng = engagements.stream().filter(e -> e.competitionId().equals(c.id())).findFirst();
            Long equipe = eng.map(JoueurEngage::equipeId)
                    .orElse(ls.stream().map(LigneStat::equipeId).findFirst().orElse(null));
            saisons.add(new Vues.SaisonJoueur(c, equipe, eng.map(JoueurEngage::numero).orElse(null),
                    new StatsJoueur(joueur.id(), equipe, Totaux.de(ls))));
        }
        List<LigneStat> trie = journal.stream()
                .sorted(Comparator.comparing((LigneStat l) -> matchs.get(l.matchId()) == null ? null : matchs.get(l.matchId()).dateHeure(),
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        Map<CategorieStat, Performance> meilleures = new EnumMap<>(CategorieStat.class);
        CalculStats.recordsIndividuels(journal, matchs, 1).forEach((cat, perfs) -> {
            if (!perfs.isEmpty()) {
                meilleures.put(cat, perfs.get(0));
            }
        });
        Long actuelle = saisons.stream().map(Vues.SaisonJoueur::equipeId).filter(Objects::nonNull).findFirst().orElse(null);
        List<Long> equipes = Stream.concat(saisons.stream().map(Vues.SaisonJoueur::equipeId),
                matchs.values().stream().flatMap(m -> Stream.of(m.domicileId(), m.exterieurId()))).toList();
        return new Vues.FicheJoueur(joueur, actuelle, saisons, trie, matchs, meilleures,
                refs(equipes, List.of(joueur.id()), cs.values()));
    }

    @Override
    public Vues.Recherche rechercher(String texte) {
        if (texte == null || texte.isBlank() || texte.strip().length() < 2) {
            return new Vues.Recherche(List.of(), List.of(), List.of());
        }
        String t = texte.strip();
        return new Vues.Recherche(referentiel.rechercherJoueurs(t, 8), referentiel.rechercherEquipes(t, 6),
                contenus.rechercherActualites(t, 5));
    }

    private static boolean estId(String s) {
        return s != null && s.chars().allMatch(Character::isDigit) && !s.isEmpty();
    }

    private Vues.Refs refs(List<Long> equipes, List<Long> joueurs, java.util.Collection<Competition> cs) {
        var e = equipes.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        var j = joueurs.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, Competition> c = new LinkedHashMap<>();
        cs.forEach(x -> c.put(x.id(), x));
        return new Vues.Refs(e.isEmpty() ? Map.of() : referentiel.equipes(e), j.isEmpty() ? Map.of() : referentiel.joueurs(j), c);
    }
}
