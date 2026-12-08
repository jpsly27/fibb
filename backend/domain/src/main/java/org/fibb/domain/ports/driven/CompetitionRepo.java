package org.fibb.domain.ports.driven;

import org.fibb.domain.models.competitions.Competition;
import org.fibb.domain.models.competitions.JoueurEngage;
import org.fibb.domain.models.competitions.LigneStat;
import org.fibb.domain.models.competitions.Match;
import org.fibb.domain.models.competitions.MembreStaff;
import org.fibb.domain.models.competitions.Participation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CompetitionRepo {

    List<Competition> competitions(String saisonId);

    Optional<Competition> competition(String id);

    List<Participation> participations(String competitionId);

    /** Compétitions où l'équipe est engagée, la plus récente en premier. */
    List<Competition> competitionsEquipe(Long equipeId);

    List<Match> matchs(String competitionId);

    Optional<Match> match(Long id);

    List<Match> matchsParIds(java.util.Collection<Long> ids);

    List<Match> matchsEquipe(Long equipeId);

    /** Matchs de toutes les compétitions entre deux dates (incluses). */
    List<Match> matchsEntre(LocalDateTime debut, LocalDateTime fin);

    List<LigneStat> lignes(String competitionId);

    List<LigneStat> lignesMatch(Long matchId);

    List<LigneStat> lignesJoueur(Long joueurId);

    List<JoueurEngage> effectif(String competitionId, Long equipeId);

    List<JoueurEngage> engagementsJoueur(Long joueurId);

    List<MembreStaff> staff(String competitionId, Long equipeId);
}
