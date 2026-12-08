package org.fibb.domain.models.vues;

import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.MembreStaff;
import org.fibb.domain.models.competitions.Participation;
import org.fibb.domain.models.contenus.Actualite;
import org.fibb.domain.models.contenus.Evenement;
import org.fibb.domain.models.contenus.Video;
import org.fibb.domain.models.referentiel.Equipe;
import org.fibb.domain.models.referentiel.Joueur;
import org.fibb.domain.models.referentiel.Saison;
import org.fibb.domain.models.stats.Anomalie;
import org.fibb.domain.models.stats.CategorieStat;
import org.fibb.domain.models.stats.Leader;
import org.fibb.domain.models.stats.LigneClassement;
import org.fibb.domain.models.stats.Performance;
import org.fibb.domain.models.stats.StatsEquipe;
import org.fibb.domain.models.stats.StatsJoueur;
import org.fibb.domain.models.stats.TableauFinal;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Vues composées renvoyées par les services : les objets du domaine et les équipes / joueurs / compétitions
 * qu'ils référencent, pour que l'API n'ait pas à refaire de requêtes.
 */
public final class Vues {

    private Vues() {
    }

    /** Références résolues (équipes, joueurs, compétitions) d'une vue. */
    public record Refs(Map<Long, Equipe> equipes, Map<Long, Joueur> joueurs, Map<String, Competition> competitions) {

        public static Refs vide() {
            return new Refs(Map.of(), Map.of(), Map.of());
        }
    }

    public record Journee(int numero, LocalDate debut, LocalDate fin, int joues, int total) {
    }

    public record ResumeCompetition(Competition competition, int equipes, int matchsJoues, int matchsTotal,
                                    Integer journeeCourante, Long championId) {
    }

    public record VueCompetition(ResumeCompetition resume, List<Participation> participations, List<Journee> journees,
                                 Refs refs) {
    }

    public record VueClassement(Competition competition, Map<String, List<LigneClassement>> classements,
                                Integer qualifies, Refs refs) {
    }

    public record VueMatchs(List<Match> matchs, Refs refs) {
    }

    public record VueStatsJoueurs(Competition competition, List<StatsJoueur> stats, Map<Long, Integer> numeros,
                                  Refs refs) {
    }

    public record VueStatsEquipes(Competition competition, List<StatsEquipe> stats, Refs refs) {
    }

    public record VueLeaders(Competition competition, Map<CategorieStat, List<Leader>> leaders, Refs refs) {
    }

    public record VueRecords(Competition competition, Map<CategorieStat, List<Performance>> individuels,
                             Map<String, Performance> collectifs, Refs refs) {
    }

    public record VueJournee(Competition competition, int numero, List<Match> matchs, List<Performance> meilleurs,
                             Refs refs) {
    }

    public record VueTableau(Competition competition, List<TableauFinal.Tour> tours, Long championId, Refs refs) {
    }

    public record FicheMatch(Match match, List<LigneStat> lignes, Map<Long, Integer> numeros, List<Anomalie> anomalies,
                             List<Match> confrontations, Refs refs) {
    }

    public record FicheEquipe(Equipe equipe, List<Competition> competitions, Competition competition,
                              LigneClassement classement, List<JoueurEngage> effectif, List<StatsJoueur> statsJoueurs,
                              List<MembreStaff> staff, List<Match> calendrier, StatsEquipe stats, Refs refs) {
    }

    public record SaisonJoueur(Competition competition, Long equipeId, Integer numero, StatsJoueur stats) {
    }

    public record FicheJoueur(Joueur joueur, Long equipeActuelleId, List<SaisonJoueur> saisons, List<LigneStat> journal,
                              Map<Long, Match> matchs, Map<CategorieStat, Performance> meilleuresPerfs, Refs refs) {
    }

    public record Recherche(List<Joueur> joueurs, List<Equipe> equipes, List<Actualite> actualites) {
    }

    public record Chiffres(long clubs, long joueurs, int competitions, int matchsJoues, int pointsMarques) {
    }

    public record VueAccueil(Saison saison, List<Match> resultats, List<Match> aVenir,
                             List<VueClassement> classements, List<VueLeaders> leaders, List<Actualite> actualites,
                             List<Video> videos, List<Evenement> evenements, List<ResumeCompetition> competitions,
                             Chiffres chiffres, Refs refs) {
    }
}
