package org.fibb.domain.ports.driver;

import org.fibb.domain.models.referentiel.Saison;
import org.fibb.domain.models.stats.CategorieStat;
import org.fibb.domain.models.vues.Vues;

import java.time.LocalDate;
import java.util.List;

public interface ConsultationCompetitions {

    List<Saison> saisons();

    List<Vues.ResumeCompetition> competitions(String saisonId);

    Vues.VueCompetition competition(String id);

    Vues.VueClassement classement(String competitionId);

    Vues.VueMatchs matchs(String competitionId, Integer journee, Long equipeId);

    Vues.VueMatchs matchsEntre(LocalDate du, LocalDate au);

    Vues.VueStatsJoueurs statsJoueurs(String competitionId, CategorieStat tri);

    Vues.VueStatsEquipes statsEquipes(String competitionId);

    Vues.VueLeaders leaders(String competitionId, int nombre);

    Vues.VueRecords records(String competitionId, int nombre);

    Vues.VueJournee journee(String competitionId, int numero);

    Vues.VueTableau tableau(String competitionId);

    Vues.FicheMatch match(Long id);
}
