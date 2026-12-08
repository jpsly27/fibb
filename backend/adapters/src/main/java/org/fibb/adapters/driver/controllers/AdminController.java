package org.fibb.adapters.driver.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.fibb.adapters.responses.ConvertisseurAdmin;
import org.fibb.adapters.responses.ReponsesAdmin.*;
import org.fibb.adapters.securite.CompteConnecte;
import org.fibb.adapters.securite.NonConnecteException;
import org.fibb.adapters.securite.SessionsAdmin;
import org.fibb.domain.models.saisie.Acteur;
import org.fibb.domain.ports.driver.ConnexionAdmin;
import org.fibb.domain.ports.driver.SaisieResultats;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Back-office de saisie hebdomadaire. Toutes les routes exigent une session ; le compte est relu à chaque requête
 * (désactivé = déconnecté) et son rôle vérifié par le domaine.
 */
@Tag(name = "Back-office : saisie des résultats")
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final SaisieResultats saisie;
    private final ConnexionAdmin connexion;
    private final Clock horloge;

    public AdminController(SaisieResultats saisie, ConnexionAdmin connexion, Clock horloge) {
        this.saisie = saisie;
        this.connexion = connexion;
        this.horloge = horloge;
    }

    @GetMapping("/semaine")
    @Operation(summary = "Tableau de bord d'une semaine",
            description = "Matchs du lundi au dimanche avec l'état de leur saisie, et matchs joués plus tôt toujours sans "
                    + "résultat. Sans date : la semaine d'il y a trois jours (du lundi au mercredi, celle du week-end qui "
                    + "vient de se jouer ; ensuite la semaine en cours, les oublis restant listés en retard).")
    public SemaineDto semaine(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate jour) {
        acteur();
        return ConvertisseurAdmin.semaine(saisie.semaine(jour != null ? jour : LocalDate.now(horloge).minusDays(3)));
    }

    @GetMapping("/matchs/{id}/feuille")
    @Operation(summary = "Feuille de match à saisir", description = "Brouillon en cours, sinon résultat publié, sinon vierge.")
    public FeuilleSaisieDto feuille(@PathVariable Long id) {
        acteur();
        return ConvertisseurAdmin.feuille(saisie.feuille(id));
    }

    @PostMapping("/matchs/{id}/controle")
    @Operation(summary = "Contrôler une saisie sans l'enregistrer")
    public ResultatSaisieDto controler(@PathVariable Long id, @RequestBody SaisieDto corps) {
        acteur();
        return ConvertisseurAdmin.resultat(saisie.controler(id, ConvertisseurAdmin.saisie(corps)));
    }

    @PutMapping("/matchs/{id}/brouillon")
    @Operation(summary = "Enregistrer le brouillon", description = "Invisible sur le site tant qu'il n'est pas publié.")
    public ResultatSaisieDto brouillon(@PathVariable Long id, @RequestBody SaisieDto corps) {
        return ConvertisseurAdmin.resultat(saisie.enregistrerBrouillon(id, ConvertisseurAdmin.saisie(corps), acteur()));
    }

    @DeleteMapping("/matchs/{id}/brouillon")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Abandonner le brouillon")
    public void abandonner(@PathVariable Long id) {
        saisie.abandonnerBrouillon(id, acteur());
    }

    @PostMapping("/matchs/{id}/publication")
    @Operation(summary = "Publier le résultat",
            description = "422 FEUILLE_NON_PUBLIABLE tant qu'il reste une erreur. Classements et statistiques se "
                    + "recalculent aussitôt.")
    public ResultatSaisieDto publier(@PathVariable Long id, @RequestBody SaisieDto corps) {
        return ConvertisseurAdmin.resultat(saisie.publier(id, ConvertisseurAdmin.saisie(corps), acteur()));
    }

    @PostMapping("/matchs/{id}/report")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Reporter un match (administrateur)")
    public void reporter(@PathVariable Long id) {
        saisie.reporter(id, acteur());
    }

    @PutMapping("/matchs/{id}/programmation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Fixer une nouvelle date (administrateur)")
    public void programmer(@PathVariable Long id, @RequestBody ProgrammationRequete corps) {
        saisie.programmer(id, corps.dateHeure(), corps.salle(), acteur());
    }

    @GetMapping("/journal")
    @Operation(summary = "Journal des modifications", description = "Les plus récentes d'abord (200 au plus).")
    public List<EntreeJournalDto> journal(@RequestParam(defaultValue = "100") int limite) {
        acteur();
        return saisie.journal(limite).stream().map(ConvertisseurAdmin::journal).toList();
    }

    private Acteur acteur() {
        CompteConnecte c = SessionsAdmin.compteConnecte();
        if (c == null) {
            throw new NonConnecteException();
        }
        return connexion.compteActif(c.id()).map(Acteur::de).orElseThrow(NonConnecteException::new);
    }
}
