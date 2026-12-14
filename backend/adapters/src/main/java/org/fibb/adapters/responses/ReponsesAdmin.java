package org.fibb.adapters.responses;

import org.fibb.adapters.responses.Reponses.AnomalieDto;
import org.fibb.adapters.responses.Reponses.CompetitionRef;
import org.fibb.adapters.responses.Reponses.EquipeRef;
import org.fibb.adapters.responses.Reponses.JoueurRef;
import org.fibb.adapters.responses.Reponses.MatchDto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Requêtes et réponses du back-office (/api/v1/auth, /api/v1/admin). */
public final class ReponsesAdmin {

    private ReponsesAdmin() {
    }

    // ---- Connexion ----------------------------------------------------------------------------------------------

    public record ConnexionRequete(String email, String motDePasse) {
    }

    public record CompteDto(Long id, String email, String nom, String role, String roleLibelle) {
    }

    // ---- Tableau de bord ----------------------------------------------------------------------------------------

    public record BrouillonDto(String auteur, Instant majLe) {
    }

    public record LigneSemaineDto(MatchDto match, String etat, BrouillonDto brouillon, int erreurs, int alertes) {
    }

    public record SemaineDto(LocalDate debut, LocalDate fin, LocalDate precedente, LocalDate suivante,
                             List<CompetitionRef> competitions, List<LigneSemaineDto> matchs,
                             List<LigneSemaineDto> enRetard) {
    }

    // ---- Feuille de match ---------------------------------------------------------------------------------------

    public record PeriodeSaisieDto(Integer numero, Integer domicile, Integer exterieur) {
    }

    /**
     * Une ligne par joueur ; les nombres absents valent 0. {@code points} renseigné : feuille « points par joueur »,
     * les autres valeurs sont ignorées.
     */
    public record LigneSaisieDto(Long equipeId, Long joueurId, Boolean titulaire, Integer minutes, Integer tirs2Reussis,
                                 Integer tirs2Tentes, Integer tirs3Reussis, Integer tirs3Tentes, Integer lfReussis,
                                 Integer lfTentes, Integer rebondsOffensifs, Integer rebondsDefensifs, Integer passes,
                                 Integer ballesPerdues, Integer interceptions, Integer contres, Integer fautes,
                                 Integer fautesProvoquees, Integer plusMoins, Integer points) {
    }

    /** Saisie envoyée par le formulaire, et renvoyée telle quelle pour reprendre un brouillon ou corriger. */
    public record SaisieDto(String statut, Integer scoreDomicile, Integer scoreExterieur, Long forfaitEquipeId,
                            List<PeriodeSaisieDto> periodes, List<LigneSaisieDto> lignes) {
    }

    public record JoueurFeuilleDto(JoueurRef joueur, Integer numero) {
    }

    public record EquipeFeuilleDto(EquipeRef equipe, List<JoueurFeuilleDto> effectif) {
    }

    public record EntreeJournalDto(Long id, Instant quand, String auteur, String action, String actionLibelle,
                                   Long matchId, String resume) {
    }

    public record FeuilleSaisieDto(MatchDto match, CompetitionRef competition, EquipeFeuilleDto domicile,
                                   EquipeFeuilleDto exterieur, SaisieDto saisie, String source, BrouillonDto brouillon,
                                   List<AnomalieDto> anomalies, List<EntreeJournalDto> historique) {
    }

    public record ResultatSaisieDto(MatchDto match, List<AnomalieDto> anomalies, boolean publiable, boolean publiee) {
    }

    // ---- Calendrier ---------------------------------------------------------------------------------------------

    public record ProgrammationRequete(LocalDateTime dateHeure, String salle) {
    }
}
