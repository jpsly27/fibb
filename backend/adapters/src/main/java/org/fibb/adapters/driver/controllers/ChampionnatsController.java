package org.fibb.adapters.driver.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.fibb.adapters.responses.Convertisseur;
import org.fibb.adapters.responses.Reponses.*;
import org.fibb.domain.exceptions.DonneesInvalidesException;
import org.fibb.domain.models.stats.CategorieStat;
import org.fibb.domain.models.vues.Vues;
import org.fibb.domain.ports.driver.ConsultationCompetitions;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Championnats : saisons, compétitions (N1 à N4 et Espoirs, hommes et dames), classements, calendrier,
 * statistiques, leaders, records et phase finale. Tout est calculé à partir des résultats et feuilles de match.
 */
@Tag(name = "Championnats")
@RestController
@RequestMapping("/api/v1")
public class ChampionnatsController {

    private static final int PERIODE_MAX_JOURS = 92;

    private final ConsultationCompetitions competitions;
    private final Clock horloge;

    public ChampionnatsController(ConsultationCompetitions competitions, Clock horloge) {
        this.competitions = competitions;
        this.horloge = horloge;
    }

    @Operation(summary = "Saisons, la plus récente d'abord")
    @GetMapping("/saisons")
    public List<SaisonDto> saisons() {
        return competitions.saisons().stream().map(Convertisseur::saison).toList();
    }

    @Operation(summary = "Compétitions d'une saison (saison courante par défaut)")
    @GetMapping("/competitions")
    public List<ResumeCompetitionDto> competitions(@RequestParam(required = false) String saison) {
        List<Vues.ResumeCompetition> resumes = competitions.competitions(saison);
        return resumes.stream().map(r -> new Convertisseur(null).resume(r)).toList();
    }

    @Operation(summary = "Compétition : équipes engagées et journées")
    @GetMapping("/competitions/{id}")
    public CompetitionDto competition(@PathVariable String id) {
        Vues.VueCompetition v = competitions.competition(id);
        return new Convertisseur(v.refs()).competition(v);
    }

    @Operation(summary = "Classement (règles FIBA : 2 pts la victoire, 1 la défaite, 0 le forfait)")
    @GetMapping("/competitions/{id}/classement")
    public ClassementDto classement(@PathVariable String id) {
        Vues.VueClassement v = competitions.classement(id);
        return new Convertisseur(v.refs()).classement(v);
    }

    @Operation(summary = "Calendrier et résultats, filtrables par journée ou par équipe")
    @GetMapping("/competitions/{id}/matchs")
    public List<MatchDto> matchs(@PathVariable String id, @RequestParam(required = false) Integer journee,
                                 @RequestParam(required = false) Long equipe) {
        Vues.VueMatchs v = competitions.matchs(id, journee, equipe);
        return new Convertisseur(v.refs()).matchs(v.matchs());
    }

    @Operation(summary = "Statistiques individuelles (cumuls, moyennes, pourcentages), triées par catégorie")
    @GetMapping("/competitions/{id}/statistiques/joueurs")
    public StatsJoueursDto statsJoueurs(@PathVariable String id,
                                        @RequestParam(defaultValue = "POINTS") CategorieStat tri) {
        Vues.VueStatsJoueurs v = competitions.statsJoueurs(id, tri);
        return new Convertisseur(v.refs()).statsJoueurs(v, tri);
    }

    @Operation(summary = "Statistiques par équipe (attaque et défense)")
    @GetMapping("/competitions/{id}/statistiques/equipes")
    public StatsEquipesDto statsEquipes(@PathVariable String id) {
        Vues.VueStatsEquipes v = competitions.statsEquipes(id);
        return new Convertisseur(v.refs()).statsEquipes(v);
    }

    @Operation(summary = "Meilleurs joueurs par catégorie (moyennes ; seuils d'éligibilité appliqués)")
    @GetMapping("/competitions/{id}/leaders")
    public LeadersDto leaders(@PathVariable String id, @RequestParam(defaultValue = "5") int nombre) {
        Vues.VueLeaders v = competitions.leaders(id, borne(nombre));
        return new Convertisseur(v.refs()).leaders(v);
    }

    @Operation(summary = "Records de la saison (individuels sur un match et collectifs)")
    @GetMapping("/competitions/{id}/records")
    public RecordsDto records(@PathVariable String id, @RequestParam(defaultValue = "5") int nombre) {
        Vues.VueRecords v = competitions.records(id, borne(nombre));
        return new Convertisseur(v.refs()).records(v);
    }

    @Operation(summary = "Une journée : matchs et meilleures performances")
    @GetMapping("/competitions/{id}/journees/{numero}")
    public VueJourneeDto journee(@PathVariable String id, @PathVariable int numero) {
        Vues.VueJournee v = competitions.journee(id, numero);
        return new Convertisseur(v.refs()).journee(v);
    }

    @Operation(summary = "Tableau de la phase finale (séries déduites des matchs)")
    @GetMapping("/competitions/{id}/tableau")
    public TableauDto tableau(@PathVariable String id) {
        Vues.VueTableau v = competitions.tableau(id);
        return new Convertisseur(v.refs()).tableau(v);
    }

    @Operation(summary = "Fiche de match : feuille de match, contrôles de cohérence, confrontations")
    @GetMapping("/matchs/{id}")
    public FicheMatchDto match(@PathVariable Long id) {
        Vues.FicheMatch f = competitions.match(id);
        return new Convertisseur(f.refs()).ficheMatch(f);
    }

    @Operation(summary = "Matchs de toutes les compétitions sur une période (par défaut : J-7 à J+7)")
    @GetMapping("/matchs")
    public List<MatchDto> matchsEntre(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        LocalDate aujourdhui = LocalDate.now(horloge);
        LocalDate debut = du != null ? du : aujourdhui.minusDays(7);
        LocalDate fin = au != null ? au : debut.plusDays(14);
        if (fin.isBefore(debut) || ChronoUnit.DAYS.between(debut, fin) > PERIODE_MAX_JOURS) {
            throw new DonneesInvalidesException("PERIODE_INVALIDE",
                    "La période doit aller du plus ancien au plus récent, sur " + PERIODE_MAX_JOURS + " jours au plus.",
                    Map.of("du", debut.toString(), "au", fin.toString()));
        }
        Vues.VueMatchs v = competitions.matchsEntre(debut, fin);
        return new Convertisseur(v.refs()).matchs(v.matchs());
    }

    private static int borne(int nombre) {
        return Math.max(1, Math.min(nombre, 50));
    }
}
